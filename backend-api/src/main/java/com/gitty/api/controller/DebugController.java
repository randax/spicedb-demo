package com.gitty.api.controller;

import com.authzed.api.v1.ReadSchemaRequest;
import com.authzed.api.v1.ReadSchemaResponse;
import com.authzed.api.v1.SchemaServiceGrpc;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

@RestController
@RequestMapping("/api/debug")
public class DebugController {

    private static final Logger log = LoggerFactory.getLogger(DebugController.class);

    private final SchemaServiceGrpc.SchemaServiceBlockingStub schemaStub;

    public DebugController(SchemaServiceGrpc.SchemaServiceBlockingStub schemaStub) {
        this.schemaStub = schemaStub;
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
}
