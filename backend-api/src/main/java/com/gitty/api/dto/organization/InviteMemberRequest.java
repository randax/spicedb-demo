package com.gitty.api.dto.organization;

import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;

import java.util.List;
import java.util.UUID;

public record InviteMemberRequest(
        @NotEmpty(message = "At least one user ID is required")
        List<UUID> userIds,

        @NotNull(message = "Role is required")
        OrganizationRole role
) {
}
