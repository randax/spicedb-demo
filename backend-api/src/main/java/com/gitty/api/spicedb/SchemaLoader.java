package com.gitty.api.spicedb;

import com.authzed.api.v1.SchemaServiceGrpc;
import com.authzed.api.v1.WriteSchemaRequest;
import com.authzed.api.v1.WriteSchemaResponse;
import com.gitty.api.entity.SchemaVersion;
import com.gitty.api.repository.SchemaVersionRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.stereotype.Component;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.HexFormat;

@Component
public class SchemaLoader implements ApplicationRunner {

    private static final Logger log = LoggerFactory.getLogger(SchemaLoader.class);

    private final SchemaServiceGrpc.SchemaServiceBlockingStub schemaStub;
    private final SchemaVersionRepository schemaVersionRepository;

    public SchemaLoader(SchemaServiceGrpc.SchemaServiceBlockingStub schemaStub,
                        SchemaVersionRepository schemaVersionRepository) {
        this.schemaStub = schemaStub;
        this.schemaVersionRepository = schemaVersionRepository;
    }

    @Override
    public void run(ApplicationArguments args) {
        log.info("Loading SpiceDB schema from database");

        try {
            SchemaVersion currentVersion = schemaVersionRepository.findByIsCurrent(true)
                    .orElseThrow(() -> new RuntimeException(
                            "No current schema version found in database. Schema must be seeded via migration."));

            String schemaContent = currentVersion.getSchemaContent();
            String schemaHash = computeHash(schemaContent);
            log.info("Schema version {} loaded ({} bytes, hash: {})",
                    currentVersion.getVersionNumber(), schemaContent.length(), schemaHash);

            WriteSchemaRequest request = WriteSchemaRequest.newBuilder()
                    .setSchema(schemaContent)
                    .build();

            WriteSchemaResponse response = schemaStub.writeSchema(request);
            log.info("SpiceDB schema loaded successfully (version: {}, hash: {})",
                    currentVersion.getVersionNumber(), schemaHash);

        } catch (Exception e) {
            log.error("Failed to load SpiceDB schema: {}", e.getMessage(), e);
            throw new RuntimeException("Failed to load SpiceDB schema on startup", e);
        }
    }

    private String computeHash(String content) {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            byte[] hash = digest.digest(content.getBytes(StandardCharsets.UTF_8));
            return HexFormat.of().formatHex(hash).substring(0, 12);
        } catch (Exception e) {
            return "unknown";
        }
    }
}
