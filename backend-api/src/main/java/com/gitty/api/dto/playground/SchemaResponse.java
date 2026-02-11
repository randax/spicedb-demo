package com.gitty.api.dto.playground;

import java.time.Instant;

public record SchemaResponse(
        String schemaContent,
        String currentVersion,
        Instant lastModified
) {}
