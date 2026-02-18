package com.gitty.api.service;

import com.gitty.api.dto.debug.RelationshipGraphResponse;
import com.gitty.api.dto.debug.RelationshipGraphResponse.GraphEdge;
import com.gitty.api.dto.debug.RelationshipGraphResponse.GraphNode;
import com.gitty.api.entity.BranchProtectionRule;
import com.gitty.api.entity.Organization;
import com.gitty.api.entity.PullRequest;
import com.gitty.api.entity.Repository;
import com.gitty.api.entity.Team;
import com.gitty.api.entity.User;
import com.gitty.api.repository.BranchProtectionRuleRepository;
import com.gitty.api.repository.OrganizationRepository;
import com.gitty.api.repository.PullRequestRepository;
import com.gitty.api.repository.RepositoryRepository;
import com.gitty.api.repository.TeamRepository;
import com.gitty.api.repository.UserRepository;
import com.gitty.api.spicedb.model.SpiceDBRelationship;
import com.gitty.api.spicedb.service.RelationshipWriter;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

@Service
public class RelationshipGraphService {

    private static final int MAX_DISCOVERY_NODES = 20;

    private final RelationshipWriter relationshipWriter;
    private final UserRepository userRepository;
    private final TeamRepository teamRepository;
    private final OrganizationRepository organizationRepository;
    private final RepositoryRepository repositoryRepository;
    private final PullRequestRepository pullRequestRepository;
    private final BranchProtectionRuleRepository branchProtectionRuleRepository;

    public RelationshipGraphService(RelationshipWriter relationshipWriter,
                                    UserRepository userRepository,
                                    TeamRepository teamRepository,
                                    OrganizationRepository organizationRepository,
                                    RepositoryRepository repositoryRepository,
                                    PullRequestRepository pullRequestRepository,
                                    BranchProtectionRuleRepository branchProtectionRuleRepository) {
        this.relationshipWriter = relationshipWriter;
        this.userRepository = userRepository;
        this.teamRepository = teamRepository;
        this.organizationRepository = organizationRepository;
        this.repositoryRepository = repositoryRepository;
        this.pullRequestRepository = pullRequestRepository;
        this.branchProtectionRuleRepository = branchProtectionRuleRepository;
    }

    public RelationshipGraphResponse buildGraph(
            String resourceType,
            String resourceId,
            String subjectType,
            String subjectId) {

        Map<String, GraphNode> nodeMap = new LinkedHashMap<>();
        List<GraphEdge> edges = new ArrayList<>();
        Set<String> visitedResources = new HashSet<>();
        Map<String, String> labelCache = new HashMap<>();

        String rootNodeId = toNodeId(resourceType, resourceId);
        nodeMap.put(rootNodeId, GraphNode.builder()
                .id(rootNodeId)
                .type(resourceType)
                .label(resolveLabel(resourceType, resourceId, labelCache))
                .highlighted(true)
                .build());

        discoverRelationships(resourceType, resourceId, nodeMap, edges, visitedResources, labelCache);

        String subjectNodeId = toNodeId(subjectType, subjectId);
        nodeMap.computeIfAbsent(subjectNodeId, id -> GraphNode.builder()
                .id(id)
                .type(subjectType)
                .label(resolveLabel(subjectType, subjectId, labelCache))
                .highlighted(false)
                .build());

        highlightPath(edges, nodeMap, subjectNodeId, rootNodeId);

        GraphNode subjectNode = nodeMap.get(subjectNodeId);
        if (subjectNode != null) {
            subjectNode.setHighlighted(true);
        }

        return RelationshipGraphResponse.builder()
                .nodes(new ArrayList<>(nodeMap.values()))
                .edges(edges)
                .build();
    }

    private void discoverRelationships(
            String resourceType,
            String resourceId,
            Map<String, GraphNode> nodeMap,
            List<GraphEdge> edges,
            Set<String> visited,
            Map<String, String> labelCache) {

        String key = toNodeId(resourceType, resourceId);
        if (visited.contains(key)) {
            return;
        }
        visited.add(key);

        List<SpiceDBRelationship> relationships = relationshipWriter.readRelationships(resourceType, resourceId, null);

        for (SpiceDBRelationship rel : relationships) {
            String subjectNodeId = toNodeId(rel.getSubjectType(), rel.getSubjectId());

            nodeMap.computeIfAbsent(subjectNodeId, id -> GraphNode.builder()
                    .id(id)
                    .type(rel.getSubjectType())
                    .label(resolveLabel(rel.getSubjectType(), rel.getSubjectId(), labelCache))
                    .highlighted(false)
                    .build());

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

            if (!"user".equals(rel.getSubjectType()) && visited.size() < MAX_DISCOVERY_NODES) {
                discoverRelationships(
                        rel.getSubjectType(),
                        rel.getSubjectId(),
                        nodeMap,
                        edges,
                        visited,
                        labelCache);
            }
        }
    }

    private void highlightPath(
            List<GraphEdge> edges,
            Map<String, GraphNode> nodeMap,
            String subjectNodeId,
            String rootNodeId) {

        Set<String> reachableFromSubject = new HashSet<>();
        reachableFromSubject.add(subjectNodeId);

        boolean changed = true;
        while (changed) {
            changed = false;
            for (GraphEdge edge : edges) {
                if (reachableFromSubject.contains(edge.getSource()) && !reachableFromSubject.contains(edge.getTarget())) {
                    reachableFromSubject.add(edge.getTarget());
                    changed = true;
                }
            }
        }

        for (GraphEdge edge : edges) {
            if (reachableFromSubject.contains(edge.getSource()) && reachableFromSubject.contains(edge.getTarget())) {
                edge.setHighlighted(true);
                GraphNode sourceNode = nodeMap.get(edge.getSource());
                if (sourceNode != null) {
                    sourceNode.setHighlighted(true);
                }
                GraphNode targetNode = nodeMap.get(edge.getTarget());
                if (targetNode != null) {
                    targetNode.setHighlighted(true);
                }
            }
        }

        GraphNode rootNode = nodeMap.get(rootNodeId);
        if (rootNode != null) {
            rootNode.setHighlighted(true);
        }
    }

    private String resolveLabel(String type, String id, Map<String, String> cache) {
        String cacheKey = toNodeId(type, id);
        if (cache.containsKey(cacheKey)) {
            return cache.get(cacheKey);
        }

        String label = switch (type) {
            case "user" -> resolveUserLabel(id);
            case "organization" -> resolveOrganizationLabel(id);
            case "team" -> resolveTeamLabel(id);
            case "repository" -> resolveRepositoryLabel(id);
            case "pull_request" -> resolvePullRequestLabel(id);
            case "branch" -> resolveBranchLabel(id);
            default -> fallbackTypeId(type, id);
        };

        cache.put(cacheKey, label);
        return label;
    }

    private String resolveUserLabel(String id) {
        return parseUuid(id)
                .flatMap(userRepository::findById)
                .map(user -> {
                    String base = hasText(user.getDisplayName())
                            ? user.getDisplayName() + " (@" + user.getUsername() + ")"
                            : "@" + user.getUsername();
                    return base + " · " + shortId(id);
                })
                .orElse(fallbackTypeId("user", id));
    }

    private String resolveOrganizationLabel(String id) {
        return parseUuid(id)
                .flatMap(organizationRepository::findById)
                .map(org -> organizationDisplayName(org) + " · " + shortId(id))
                .orElse(fallbackTypeId("organization", id));
    }

    private String resolveTeamLabel(String id) {
        return parseUuid(id)
                .flatMap(teamRepository::findById)
                .map(team -> team.getName() + " · " + shortId(id))
                .orElse(fallbackTypeId("team", id));
    }

    private String resolveRepositoryLabel(String id) {
        return parseUuid(id)
                .flatMap(repositoryRepository::findById)
                .map(repo -> repo.getOrganization().getName() + "/" + repo.getName() + " · " + shortId(id))
                .orElse(fallbackTypeId("repository", id));
    }

    private String resolvePullRequestLabel(String id) {
        return parseUuid(id)
                .flatMap(pullRequestRepository::findById)
                .map(pr -> {
                    Repository repo = pr.getRepository();
                    return repo.getOrganization().getName()
                            + "/"
                            + repo.getName()
                            + "#"
                            + pr.getPrNumber()
                            + " · "
                            + shortId(id);
                })
                .orElse(fallbackTypeId("pull_request", id));
    }

    private String resolveBranchLabel(String id) {
        Optional<BranchProtectionRule> rule = parseUuid(id).flatMap(branchProtectionRuleRepository::findById);
        if (rule.isPresent()) {
            BranchProtectionRule branchRule = rule.get();
            Repository repository = branchRule.getRepository();
            return branchRule.getBranchPattern()
                    + " ("
                    + repository.getOrganization().getName()
                    + "/"
                    + repository.getName()
                    + ") · "
                    + shortId(id);
        }
        return "branch/" + id + " · " + shortId(id);
    }

    private String organizationDisplayName(Organization org) {
        if (hasText(org.getDisplayName())) {
            return org.getDisplayName();
        }
        return org.getName();
    }

    private String shortId(String id) {
        return id.length() <= 8 ? id : id.substring(0, 8);
    }

    private String fallbackTypeId(String type, String id) {
        return type + "/" + id;
    }

    private Optional<UUID> parseUuid(String id) {
        try {
            return Optional.of(UUID.fromString(id));
        } catch (IllegalArgumentException e) {
            return Optional.empty();
        }
    }

    private boolean hasText(String value) {
        return value != null && !value.isBlank();
    }

    private String toNodeId(String type, String id) {
        return type + ":" + id;
    }
}
