package com.gitty.api.spicedb;

import com.authzed.api.v1.SchemaServiceGrpc;
import com.authzed.api.v1.WriteSchemaRequest;
import com.authzed.api.v1.WriteSchemaResponse;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.core.io.Resource;
import org.springframework.core.io.ResourceLoader;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.HexFormat;

@Component
public class SchemaLoader implements ApplicationRunner {

    private static final Logger log = LoggerFactory.getLogger(SchemaLoader.class);

    private final SchemaServiceGrpc.SchemaServiceBlockingStub schemaStub;
    private final ResourceLoader resourceLoader;
    private final String schemaFile;

    public SchemaLoader(SchemaServiceGrpc.SchemaServiceBlockingStub schemaStub,
                        ResourceLoader resourceLoader,
                        @Value("${spicedb.schema-file}") String schemaFile) {
        this.schemaStub = schemaStub;
        this.resourceLoader = resourceLoader;
        this.schemaFile = schemaFile;
    }

    @Override
    public void run(ApplicationArguments args) {
        log.info("Loading SpiceDB schema from {}", schemaFile);

        try {
            Resource resource = resourceLoader.getResource(schemaFile);
            if (!resource.exists()) {
                throw new IOException("Schema file not found: " + schemaFile);
            }

            String schemaContent = resource.getContentAsString(StandardCharsets.UTF_8);
            String schemaHash = computeHash(schemaContent);
            log.info("Schema file loaded ({} bytes, hash: {})", schemaContent.length(), schemaHash);

            WriteSchemaRequest request = WriteSchemaRequest.newBuilder()
                    .setSchema(schemaContent)
                    .build();

            WriteSchemaResponse response = schemaStub.writeSchema(request);
            log.info("SpiceDB schema loaded successfully (hash: {})", schemaHash);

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
