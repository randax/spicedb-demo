package com.gitty.api.controller;

import com.authzed.api.v1.ReadSchemaRequest;
import com.authzed.api.v1.ReadSchemaResponse;
import com.authzed.api.v1.SchemaServiceGrpc;
import com.gitty.api.dto.debug.RelationshipGraphResponse;
import com.gitty.api.dto.debug.RelationshipGraphResponse.GraphEdge;
import com.gitty.api.dto.debug.RelationshipGraphResponse.GraphNode;
import com.gitty.api.security.SecurityContextHelper;
import com.gitty.api.spicedb.model.SpiceDBRelationship;
import com.gitty.api.spicedb.service.AuthorizationService;
import com.gitty.api.spicedb.service.RelationshipWriter;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

@RestController
@RequestMapping("/api/debug")
public class DebugController {

    private static final Logger log = LoggerFactory.getLogger(DebugController.class);

    private final SchemaServiceGrpc.SchemaServiceBlockingStub schemaStub;
    private final RelationshipWriter relationshipWriter;
    private final AuthorizationService authorizationService;

    public DebugController(
            SchemaServiceGrpc.SchemaServiceBlockingStub schemaStub,
            RelationshipWriter relationshipWriter,
            AuthorizationService authorizationService) {
        this.schemaStub = schemaStub;
        this.relationshipWriter = relationshipWriter;
        this.authorizationService = authorizationService;
    }

    @GetMapping(value = "/spicedb/schema", produces = MediaType.TEXT_PLAIN_VALUE)
    public ResponseEntity<String> getSchema() {
        log.debug("Reading SpiceDB schema");

        try {
            ReadSchemaRequest request = ReadSchemaRequest.newBuilder().build();
            ReadSchemaResponse response = schemaStub.readSchema(request);
            return ResponseEntity.ok(response.getSchemaText());
        } catch (Exception e) {
            log.error("Failed to read SpiceDB schema: {}", e.getMessage(), e);
            return ResponseEntity.internalServerError().body("Failed to read schema: " + e.getMessage());
        }
    }

    @GetMapping("/spicedb/health")
    public ResponseEntity<Map<String, Object>> getHealth() {
        log.debug("Checking SpiceDB health");

        try {
            ReadSchemaRequest request = ReadSchemaRequest.newBuilder().build();
            ReadSchemaResponse response = schemaStub.readSchema(request);

            return ResponseEntity.ok(Map.of(
                    "status", "UP",
                    "schemaLoaded", !response.getSchemaText().isBlank()
            ));
        } catch (Exception e) {
            log.error("SpiceDB health check failed: {}", e.getMessage(), e);
            return ResponseEntity.internalServerError().body(Map.of(
                    "status", "DOWN",
                    "error", e.getMessage()
            ));
        }
    }

    @GetMapping("/relationships/{resourceType}/{resourceId}")
    public ResponseEntity<RelationshipGraphResponse> getRelationshipGraph(
            @PathVariable String resourceType,
            @PathVariable String resourceId) {

        log.debug("Building relationship graph for {}:{}", resourceType, resourceId);
        String currentUserId = SecurityContextHelper.getCurrentUserId().toString();

        try {
            Map<String, GraphNode> nodeMap = new LinkedHashMap<>();
            List<GraphEdge> edges = new ArrayList<>();
            Set<String> visitedResources = new HashSet<>();

            // Add the target resource as the root node
            String rootNodeId = resourceType + ":" + resourceId;
            nodeMap.put(rootNodeId, GraphNode.builder()
                    .id(rootNodeId)
                    .type(resourceType)
                    .label(resourceType + "/" + resourceId)
                    .highlighted(true)
                    .build());

            // Recursively discover relationships starting from the target resource
            discoverRelationships(resourceType, resourceId, nodeMap, edges, visitedResources, currentUserId);

            // Add the current user node and mark it as highlighted
            String userNodeId = "user:" + currentUserId;
            if (nodeMap.containsKey(userNodeId)) {
                nodeMap.get(userNodeId).setHighlighted(true);
            }

            // Highlight edges along the path from current user to the resource
            highlightPath(edges, nodeMap, currentUserId);

            return ResponseEntity.ok(RelationshipGraphResponse.builder()
                    .nodes(new ArrayList<>(nodeMap.values()))
                    .edges(edges)
                    .build());

        } catch (Exception e) {
            log.error("Failed to build relationship graph for {}:{}: {}", resourceType, resourceId, e.getMessage(), e);
            return ResponseEntity.internalServerError().build();
        }
    }

    private void discoverRelationships(
            String resourceType,
            String resourceId,
            Map<String, GraphNode> nodeMap,
            List<GraphEdge> edges,
            Set<String> visited,
            String currentUserId) {

        String key = resourceType + ":" + resourceId;
        if (visited.contains(key)) return;
        visited.add(key);

        // Read all direct relationships on this resource
        List<SpiceDBRelationship> relationships = relationshipWriter.readRelationships(resourceType, resourceId, null);

        for (SpiceDBRelationship rel : relationships) {
            String subjectNodeId = rel.getSubjectType() + ":" + rel.getSubjectId();

            // Add subject node if not already present
            nodeMap.computeIfAbsent(subjectNodeId, id -> GraphNode.builder()
                    .id(id)
                    .type(rel.getSubjectType())
                    .label(rel.getSubjectType() + "/" + rel.getSubjectId())
                    .highlighted(false)
                    .build());

            // Build edge label, include subject relation if present (e.g., team#member)
            String edgeRelation = rel.getRelation();
            if (rel.getSubjectRelation() != null) {
                edgeRelation += " (" + rel.getSubjectRelation() + ")";
            }

            edges.add(GraphEdge.builder()
                    .source(subjectNodeId)
                    .target(key)
                    .relation(edgeRelation)
                    .highlighted(false)
                    .build());

            // Recurse into non-user subjects to discover deeper relationships (max 3 levels)
            if (!rel.getSubjectType().equals("user") && visited.size() < 20) {
                discoverRelationships(rel.getSubjectType(), rel.getSubjectId(), nodeMap, edges, visited, currentUserId);
            }
        }
    }

    private void highlightPath(List<GraphEdge> edges, Map<String, GraphNode> nodeMap, String currentUserId) {
        String userNodeId = "user:" + currentUserId;

        // Find all nodes reachable from the current user via edges (source -> target)
        Set<String> reachableFromUser = new HashSet<>();
        reachableFromUser.add(userNodeId);

        boolean changed = true;
        while (changed) {
            changed = false;
            for (GraphEdge edge : edges) {
                if (reachableFromUser.contains(edge.getSource()) && !reachableFromUser.contains(edge.getTarget())) {
                    reachableFromUser.add(edge.getTarget());
                    changed = true;
                }
            }
        }

        // Highlight edges and nodes that are on the path from user to any highlighted target
        for (GraphEdge edge : edges) {
            if (reachableFromUser.contains(edge.getSource()) && reachableFromUser.contains(edge.getTarget())) {
                edge.setHighlighted(true);
                GraphNode sourceNode = nodeMap.get(edge.getSource());
                if (sourceNode != null) {
                    sourceNode.setHighlighted(true);
                }
            }
        }
    }
}
