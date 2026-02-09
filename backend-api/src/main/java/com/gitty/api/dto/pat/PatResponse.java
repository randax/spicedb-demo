package com.gitty.api.dto.pat;

import java.time.Instant;
import java.util.UUID;

public record PatResponse(
        UUID id,
        String name,
        Instant createdAt,
        Instant lastUsedAt,
        Instant revokedAt
) {
}
