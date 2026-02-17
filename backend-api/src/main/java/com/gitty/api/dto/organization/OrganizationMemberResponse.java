package com.gitty.api.dto.organization;

import java.time.Instant;
import java.util.UUID;

public record OrganizationMemberResponse(
        UUID userId,
        String username,
        String email,
        String displayName,
        OrganizationRole role,
        Instant addedAt
) {
}
