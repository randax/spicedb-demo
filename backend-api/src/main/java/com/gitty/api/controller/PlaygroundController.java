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
        SchemaResponse response = playgroundService.applySchema(user, request.schemaContent());

        // Persist schema version so changes survive restarts and appear in history
        String versionName = request.name() != null ? request.name() : "Applied schema";
        String versionDescription = request.description() != null ? request.description() : "Schema applied via playground";
        schemaVersionService.saveVersion(user, request.schemaContent(),
                new SaveSchemaVersionRequest(versionName, versionDescription));

        return ResponseEntity.ok(response);
    }

    @PostMapping("/schema/validate")
    public ResponseEntity<SchemaValidationResponse> validateSchema(@Valid @RequestBody ApplySchemaRequest request) {
        log.debug("POST /api/playground/schema/validate");
        return ResponseEntity.ok(playgroundService.validateSchema(request.schemaContent()));
    }

    // --- Relationships ---

    @GetMapping("/relationships")
    public ResponseEntity<List<RelationshipResponse>> listRelationships(
            @RequestParam(required = false) String resourceType,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "50") int size) {
        log.debug("GET /api/playground/relationships (type={}, page={}, size={})", resourceType, page, size);
        return ResponseEntity.ok(playgroundService.listRelationships(resourceType, page, size));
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

    @DeleteMapping("/assertions/{assertionId}")
    public ResponseEntity<Void> deleteAssertion(@PathVariable UUID assertionId) {
        log.debug("DELETE /api/playground/assertions/{}", assertionId);
        playgroundService.deleteAssertion(assertionId);
        return ResponseEntity.noContent().build();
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
        // Import is handled on the frontend by parsing YAML and calling individual endpoints
        // This endpoint accepts the raw YAML and returns a summary
        return ResponseEntity.ok(Map.of("message", "Import received. Use individual endpoints to apply changes."));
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
