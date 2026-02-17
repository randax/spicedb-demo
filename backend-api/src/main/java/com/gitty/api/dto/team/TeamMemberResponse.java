package com.gitty.api.dto.team;

import java.time.Instant;
import java.util.UUID;

public record TeamMemberResponse(
        UUID userId,
        String username,
        String email,
        String displayName,
        Instant addedAt
) {
}
