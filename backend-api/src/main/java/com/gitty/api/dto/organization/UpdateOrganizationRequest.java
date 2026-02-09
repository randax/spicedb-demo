package com.gitty.api.dto.organization;

import jakarta.validation.constraints.Size;

public record UpdateOrganizationRequest(
        @Size(max = 255, message = "Display name must not exceed 255 characters")
        String displayName,

        String description
) {
}
