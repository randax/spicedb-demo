package com.gitty.api.dto.organization;

import jakarta.validation.constraints.NotNull;

public record UpdateMemberRoleRequest(
        @NotNull(message = "Role is required")
        OrganizationRole role
) {
}
