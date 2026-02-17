package com.gitty.api.controller;

import com.gitty.api.dto.playground.*;
import com.gitty.api.entity.User;
import com.gitty.api.security.SecurityContextHelper;
import com.gitty.api.service.PlaygroundService;
import com.gitty.api.service.SchemaVersionService;
import jakarta.validation.Valid;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import org.yaml.snakeyaml.Yaml;

import java.util.List;
import java.util.Map;
import java.util.UUID;

@RestController
@RequestMapping("/api/playground")
public class PlaygroundController {

    private static final Logger log = LoggerFactory.getLogger(PlaygroundController.class);

    private final PlaygroundService playgroundService;
    private final SchemaVersionService schemaVersionService;

    public PlaygroundController(PlaygroundService playgroundService,
                                SchemaVersionService schemaVersionService) {
        this.playgroundService = playgroundService;
        this.schemaVersionService = schemaVersionService;
    }

    // --- Schema ---

    @GetMapping("/schema")
    public ResponseEntity<SchemaResponse> getSchema() {
        log.debug("GET /api/playground/schema");
        return ResponseEntity.ok(playgroundService.getCurrentSchema());
    }

    @PostMapping("/schema")
    public ResponseEntity<SchemaResponse> applySchema(@Valid @RequestBody ApplySchemaRequest request) {
        log.debug("POST /api/playground/schema");
        User user = getCurrentUser();

        // Apply to SpiceDB first
        playgroundService.applySchema(user, request.schemaContent());

        // Save version and get the new version info
        String versionName = request.name() != null ? request.name() : "Applied schema";
        String versionDescription = request.description() != null ? request.description() : "Schema applied via playground";
        SchemaVersionResponse newVersion = schemaVersionService.saveVersion(user, request.schemaContent(),
                new SaveSchemaVersionRequest(versionName, versionDescription));

        // Return response with NEW version number
        return ResponseEntity.ok(new SchemaResponse(
                request.schemaContent(),
                newVersion.versionNumber(),
                newVersion.createdAt()));
    }

    @PostMapping("/schema/validate")
    public ResponseEntity<SchemaValidationResponse> validateSchema(@Valid @RequestBody ApplySchemaRequest request) {
        log.debug("POST /api/playground/schema/validate");
        return ResponseEntity.ok(playgroundService.validateSchema(request.schemaContent()));
    }

    // --- Entity Search ---

    @GetMapping("/entities/users")
    public ResponseEntity<List<EntityOption>> searchUsers(@RequestParam(required = false) String q) {
        log.debug("GET /api/playground/entities/users (q={})", q);
        return ResponseEntity.ok(playgroundService.searchUsers(q));
    }

    @GetMapping("/entities/organizations")
    public ResponseEntity<List<EntityOption>> searchOrganizations(@RequestParam(required = false) String q) {
        log.debug("GET /api/playground/entities/organizations (q={})", q);
        return ResponseEntity.ok(playgroundService.searchOrganizations(q));
    }

    @GetMapping("/entities/teams")
    public ResponseEntity<List<EntityOption>> searchTeams(@RequestParam(required = false) String q) {
        log.debug("GET /api/playground/entities/teams (q={})", q);
        return ResponseEntity.ok(playgroundService.searchTeams(q));
    }

    @GetMapping("/entities/repositories")
    public ResponseEntity<List<EntityOption>> searchRepositories(@RequestParam(required = false) String q) {
        log.debug("GET /api/playground/entities/repositories (q={})", q);
        return ResponseEntity.ok(playgroundService.searchRepositories(q));
    }

    @GetMapping("/entities/pull_requests")
    public ResponseEntity<List<EntityOption>> searchPullRequests(@RequestParam(required = false) String q) {
        log.debug("GET /api/playground/entities/pull_requests (q={})", q);
        return ResponseEntity.ok(playgroundService.searchPullRequests(q));
    }

    @GetMapping("/entities/branches")
    public ResponseEntity<List<EntityOption>> searchBranches(@RequestParam(required = false) String q) {
        log.debug("GET /api/playground/entities/branches (q={})", q);
        return ResponseEntity.ok(playgroundService.searchBranches(q));
    }

    // --- Schema Permissions ---

    @GetMapping("/schema/permissions")
    public ResponseEntity<List<String>> getSchemaPermissions(@RequestParam String resourceType) {
        log.debug("GET /api/playground/schema/permissions (resourceType={})", resourceType);
        return ResponseEntity.ok(playgroundService.getPermissionsForResourceType(resourceType));
    }

    // --- Relationships ---

    @GetMapping("/relationships")
    public ResponseEntity<PaginatedRelationshipsResponse> listRelationships(
            @RequestParam(required = false) String resourceType,
            @RequestParam(required = false) String search,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "50") int size) {
        log.debug("GET /api/playground/relationships (type={}, search={}, page={}, size={})", resourceType, search, page, size);
        return ResponseEntity.ok(playgroundService.listRelationships(resourceType, search, page, size));
    }

    @PostMapping("/relationships")
    public ResponseEntity<RelationshipResponse> createRelationship(
            @Valid @RequestBody CreateRelationshipRequest request) {
        log.debug("POST /api/playground/relationships");
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(playgroundService.createRelationship(request));
    }

    @DeleteMapping("/relationships/{relationshipId}")
    public ResponseEntity<Void> deleteRelationship(@PathVariable String relationshipId) {
        log.debug("DELETE /api/playground/relationships/{}", relationshipId);
        playgroundService.deleteRelationship(relationshipId);
        return ResponseEntity.noContent().build();
    }

    // --- Permission Check ---

    @PostMapping("/check")
    public ResponseEntity<PermissionCheckResponse> checkPermission(
            @Valid @RequestBody PermissionCheckRequest request) {
        log.debug("POST /api/playground/check");
        return ResponseEntity.ok(playgroundService.checkPermission(request));
    }

    // --- Assertions ---

    @GetMapping("/assertions")
    public ResponseEntity<List<AssertionResponse>> listAssertions() {
        log.debug("GET /api/playground/assertions");
        User user = getCurrentUser();
        return ResponseEntity.ok(playgroundService.listAssertions(user));
    }

    @PostMapping("/assertions")
    public ResponseEntity<AssertionResponse> createAssertion(
            @Valid @RequestBody CreateAssertionRequest request) {
        log.debug("POST /api/playground/assertions");
        User user = getCurrentUser();
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(playgroundService.createAssertion(user, request));
    }

    @PutMapping("/assertions/{assertionId}")
    public ResponseEntity<AssertionResponse> updateAssertion(
            @PathVariable UUID assertionId,
            @Valid @RequestBody UpdateAssertionRequest request) {
        log.debug("PUT /api/playground/assertions/{}", assertionId);
        return ResponseEntity.ok(playgroundService.updateAssertion(assertionId, request));
    }

    @DeleteMapping("/assertions/{assertionId}")
    public ResponseEntity<Void> deleteAssertion(@PathVariable UUID assertionId) {
        log.debug("DELETE /api/playground/assertions/{}", assertionId);
        playgroundService.deleteAssertion(assertionId);
        return ResponseEntity.noContent().build();
    }

    @PostMapping("/assertions/{assertionId}/run")
    public ResponseEntity<AssertionResult> runSingleAssertion(@PathVariable UUID assertionId) {
        log.debug("POST /api/playground/assertions/{}/run", assertionId);
        return ResponseEntity.ok(playgroundService.runSingleAssertion(assertionId));
    }

    @PostMapping("/assertions/validate")
    public ResponseEntity<ValidationResultResponse> runValidation() {
        log.debug("POST /api/playground/assertions/validate");
        User user = getCurrentUser();
        return ResponseEntity.ok(playgroundService.runValidation(user));
    }

    // --- Schema Versions ---

    @GetMapping("/schema/versions")
    public ResponseEntity<List<SchemaVersionResponse>> listVersions() {
        log.debug("GET /api/playground/schema/versions");
        return ResponseEntity.ok(schemaVersionService.listVersions());
    }

    @GetMapping("/schema/versions/{versionId}")
    public ResponseEntity<SchemaVersionResponse> getVersion(@PathVariable UUID versionId) {
        log.debug("GET /api/playground/schema/versions/{}", versionId);
        return ResponseEntity.ok(schemaVersionService.getVersion(versionId));
    }

    @PostMapping("/schema/versions")
    public ResponseEntity<SchemaVersionResponse> saveVersion(
            @Valid @RequestBody SaveSchemaVersionRequest request) {
        log.debug("POST /api/playground/schema/versions");
        User user = getCurrentUser();
        SchemaResponse currentSchema = playgroundService.getCurrentSchema();
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(schemaVersionService.saveVersion(user, currentSchema.schemaContent(), request));
    }

    @PostMapping("/schema/rollback/{versionId}")
    public ResponseEntity<SchemaVersionResponse> rollbackVersion(@PathVariable UUID versionId) {
        log.debug("POST /api/playground/schema/rollback/{}", versionId);
        User user = getCurrentUser();
        return ResponseEntity.ok(schemaVersionService.rollbackToVersion(user, versionId));
    }

    @GetMapping("/schema/diff")
    public ResponseEntity<Map<String, Object>> getSchemaDiff(@RequestParam UUID versionId) {
        log.debug("GET /api/playground/schema/diff (versionId={})", versionId);
        SchemaResponse currentSchema = playgroundService.getCurrentSchema();
        SchemaVersionResponse version = schemaVersionService.getVersion(versionId);
        List<String> diff = playgroundService.getDiff(currentSchema.schemaContent(), version.schemaContent());
        return ResponseEntity.ok(Map.of("diff", diff));
    }

    @GetMapping("/schema/versions/compare")
    public ResponseEntity<Map<String, Object>> compareVersions(
            @RequestParam UUID version1,
            @RequestParam UUID version2) {
        log.debug("GET /api/playground/schema/versions/compare ({} vs {})", version1, version2);
        List<String> diff = schemaVersionService.compareVersions(version1, version2);
        return ResponseEntity.ok(Map.of("diff", diff));
    }

    // --- Import/Export ---

    @PostMapping(value = "/export", produces = MediaType.TEXT_PLAIN_VALUE)
    public ResponseEntity<String> exportWorkspace() {
        log.debug("POST /api/playground/export");
        return ResponseEntity.ok(playgroundService.exportWorkspace());
    }

    @PostMapping("/import")
    public ResponseEntity<Map<String, Object>> importWorkspace(@RequestBody String yamlContent) {
        log.debug("POST /api/playground/import");
        User user = getCurrentUser();

        Yaml yaml = new Yaml();
        Map<String, Object> data;
        try {
            data = yaml.load(yamlContent);
        } catch (Exception e) {
            return ResponseEntity.badRequest().body(Map.of("error", "Invalid YAML: " + e.getMessage()));
        }

        if (data == null) {
            return ResponseEntity.badRequest().body(Map.of("error", "Empty YAML content"));
        }

        boolean schemaApplied = false;
        int relationshipsCreated = 0;
        int assertionsCreated = 0;
        List<String> errors = new java.util.ArrayList<>();

        // Apply schema
        if (data.containsKey("schema")) {
            try {
                String schema = data.get("schema").toString();
                playgroundService.applySchema(user, schema);
                String versionName = "Imported schema";
                String versionDescription = "Schema imported via YAML import";
                schemaVersionService.saveVersion(user, schema,
                        new SaveSchemaVersionRequest(versionName, versionDescription));
                schemaApplied = true;
            } catch (Exception e) {
                errors.add("Schema error: " + e.getMessage());
            }
        }

        // Create relationships
        if (data.containsKey("relationships")) {
            Object relsObj = data.get("relationships");
            if (relsObj instanceof List<?> relsList) {
                for (Object relObj : relsList) {
                    if (relObj instanceof Map<?, ?> relMap) {
                        try {
                            String resourceStr = String.valueOf(relMap.get("resource"));
                            String relation = String.valueOf(relMap.get("relation"));
                            String subjectStr = String.valueOf(relMap.get("subject"));

                            // Parse resource "type:id"
                            String[] resParts = resourceStr.split(":", 2);
                            if (resParts.length != 2) {
                                errors.add("Invalid resource format: " + resourceStr);
                                continue;
                            }

                            // Parse subject "type:id" or "type:id#relation"
                            String[] subParts = subjectStr.split(":", 2);
                            if (subParts.length != 2) {
                                errors.add("Invalid subject format: " + subjectStr);
                                continue;
                            }
                            String subjectType = subParts[0];
                            String subjectIdAndRel = subParts[1];
                            String subjectId;
                            String subjectRelation = null;
                            if (subjectIdAndRel.contains("#")) {
                                String[] idRel = subjectIdAndRel.split("#", 2);
                                subjectId = idRel[0];
                                subjectRelation = idRel[1];
                            } else {
                                subjectId = subjectIdAndRel;
                            }

                            playgroundService.createRelationship(new CreateRelationshipRequest(
                                    resParts[0], resParts[1], relation,
                                    subjectType, subjectId, subjectRelation));
                            relationshipsCreated++;
                        } catch (Exception e) {
                            errors.add("Relationship error: " + e.getMessage());
                        }
                    }
                }
            }
        }

        // Create assertions
        if (data.containsKey("assertions")) {
            Object assertionsObj = data.get("assertions");
            if (assertionsObj instanceof Map<?, ?> assertionsMap) {
                for (String assertionType : new String[]{"assertTrue", "assertFalse"}) {
                    Object typeList = assertionsMap.get(assertionType);
                    if (typeList instanceof List<?> assertions) {
                        for (Object aObj : assertions) {
                            if (aObj instanceof Map<?, ?> aMap) {
                                try {
                                    String aSubject = String.valueOf(aMap.get("subject"));
                                    String aPermission = String.valueOf(aMap.get("permission"));
                                    String aResource = String.valueOf(aMap.get("resource"));
                                    String aDescription = aMap.containsKey("description")
                                            ? String.valueOf(aMap.get("description")) : null;

                                    playgroundService.createAssertion(user, new CreateAssertionRequest(
                                            assertionType, aSubject, aPermission, aResource, aDescription));
                                    assertionsCreated++;
                                } catch (Exception e) {
                                    errors.add("Assertion error: " + e.getMessage());
                                }
                            }
                        }
                    }
                }
            }
        }

        Map<String, Object> result = new java.util.LinkedHashMap<>();
        result.put("schemaApplied", schemaApplied);
        result.put("relationshipsCreated", relationshipsCreated);
        result.put("assertionsCreated", assertionsCreated);
        if (!errors.isEmpty()) {
            result.put("errors", errors);
        }
        return ResponseEntity.ok(result);
    }

    private User getCurrentUser() {
        try {
            return SecurityContextHelper.getCurrentUser();
        } catch (Exception e) {
            log.debug("No authenticated user for playground operation");
            return null;
        }
    }
}
