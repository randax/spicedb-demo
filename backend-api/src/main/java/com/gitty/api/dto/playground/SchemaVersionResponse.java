package com.gitty.api.dto.playground;

import com.gitty.api.dto.user.UserResponse;

import java.time.Instant;
import java.util.UUID;

public record SchemaVersionResponse(
        UUID id,
        String versionNumber,
        String name,
        String description,
        UserResponse createdBy,
        Instant createdAt,
        boolean isCurrent,
        String schemaContent
) {}
