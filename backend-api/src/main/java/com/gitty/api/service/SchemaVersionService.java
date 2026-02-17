package com.gitty.api.service;

import com.gitty.api.dto.playground.SaveSchemaVersionRequest;
import com.gitty.api.dto.playground.SchemaVersionResponse;
import com.gitty.api.dto.user.UserResponse;
import com.gitty.api.entity.SchemaVersion;
import com.gitty.api.entity.User;
import com.gitty.api.repository.SchemaVersionRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.UUID;
import java.util.stream.Collectors;

@Service
public class SchemaVersionService {

    private static final Logger log = LoggerFactory.getLogger(SchemaVersionService.class);

    private final SchemaVersionRepository schemaVersionRepository;
    private final PlaygroundService playgroundService;

    public SchemaVersionService(SchemaVersionRepository schemaVersionRepository,
                                PlaygroundService playgroundService) {
        this.schemaVersionRepository = schemaVersionRepository;
        this.playgroundService = playgroundService;
    }

    public List<SchemaVersionResponse> listVersions() {
        return schemaVersionRepository.findAllByOrderByCreatedAtDesc().stream()
                .map(this::toResponse)
                .collect(Collectors.toList());
    }

    public SchemaVersionResponse getVersion(UUID versionId) {
        SchemaVersion version = schemaVersionRepository.findById(versionId)
                .orElseThrow(() -> new RuntimeException("Schema version not found: " + versionId));
        return toResponse(version);
    }

    public SchemaVersionResponse getCurrentVersion() {
        SchemaVersion version = schemaVersionRepository.findByIsCurrent(true)
                .orElseThrow(() -> new RuntimeException("No current schema version found"));
        return toResponse(version);
    }

    @Transactional
    public SchemaVersionResponse saveVersion(User user, String schemaContent, SaveSchemaVersionRequest request) {
        log.info("Saving schema version '{}' by user {}", request.name(),
                user != null ? user.getUsername() : "system");

        String nextVersion = computeNextVersion();

        // Unmark current version
        schemaVersionRepository.findByIsCurrent(true).ifPresent(current -> {
            current.setCurrent(false);
            schemaVersionRepository.save(current);
        });

        SchemaVersion version = SchemaVersion.builder()
                .versionNumber(nextVersion)
                .name(request.name())
                .description(request.description())
                .schemaContent(schemaContent)
                .createdBy(user)
                .isCurrent(true)
                .build();

        version = schemaVersionRepository.save(version);
        log.info("Schema version {} saved successfully", nextVersion);

        return toResponse(version);
    }

    @Transactional
    public SchemaVersionResponse rollbackToVersion(User user, UUID versionId) {
        SchemaVersion targetVersion = schemaVersionRepository.findById(versionId)
                .orElseThrow(() -> new RuntimeException("Schema version not found: " + versionId));

        log.info("Rolling back to schema version {} by user {}", targetVersion.getVersionNumber(),
                user != null ? user.getUsername() : "system");

        // Apply the schema to SpiceDB
        playgroundService.applySchema(user, targetVersion.getSchemaContent());

        // Save as a new version (rollback creates history, doesn't delete)
        String nextVersion = computeNextVersion();

        // Unmark current version
        schemaVersionRepository.findByIsCurrent(true).ifPresent(current -> {
            current.setCurrent(false);
            schemaVersionRepository.save(current);
        });

        SchemaVersion newVersion = SchemaVersion.builder()
                .versionNumber(nextVersion)
                .name("Rollback to " + targetVersion.getVersionNumber())
                .description("Rolled back to version " + targetVersion.getVersionNumber() +
                        " (" + targetVersion.getName() + ")")
                .schemaContent(targetVersion.getSchemaContent())
                .createdBy(user)
                .isCurrent(true)
                .build();

        newVersion = schemaVersionRepository.save(newVersion);
        log.info("Rollback complete - new version {} created", nextVersion);

        return toResponse(newVersion);
    }

    public List<String> compareVersions(UUID version1Id, UUID version2Id) {
        SchemaVersion v1 = schemaVersionRepository.findById(version1Id)
                .orElseThrow(() -> new RuntimeException("Schema version not found: " + version1Id));
        SchemaVersion v2 = schemaVersionRepository.findById(version2Id)
                .orElseThrow(() -> new RuntimeException("Schema version not found: " + version2Id));

        return playgroundService.getDiff(v1.getSchemaContent(), v2.getSchemaContent());
    }

    private String computeNextVersion() {
        List<SchemaVersion> versions = schemaVersionRepository.findAllByOrderByCreatedAtDesc();
        if (versions.isEmpty()) {
            return "v1.0.0";
        }

        String latestVersion = versions.get(0).getVersionNumber();
        // Parse version like "v1.2.3"
        try {
            String numberPart = latestVersion.startsWith("v") ? latestVersion.substring(1) : latestVersion;
            String[] parts = numberPart.split("\\.");
            int major = Integer.parseInt(parts[0]);
            int minor = Integer.parseInt(parts[1]);
            int patch = parts.length > 2 ? Integer.parseInt(parts[2]) : 0;

            return "v" + major + "." + (minor + 1) + "." + patch;
        } catch (Exception e) {
            // Fallback: just increment a counter
            return "v1." + versions.size() + ".0";
        }
    }

    private SchemaVersionResponse toResponse(SchemaVersion version) {
        UserResponse userResponse = null;
        if (version.getCreatedBy() != null) {
            User u = version.getCreatedBy();
            userResponse = new UserResponse(u.getId(), u.getUsername(), u.getEmail(),
                    u.getDisplayName(), u.getAvatarUrl(), u.getCreatedAt());
        }
        return new SchemaVersionResponse(
                version.getId(),
                version.getVersionNumber(),
                version.getName(),
                version.getDescription(),
                userResponse,
                version.getCreatedAt(),
                version.isCurrent(),
                version.getSchemaContent()
        );
    }
}
