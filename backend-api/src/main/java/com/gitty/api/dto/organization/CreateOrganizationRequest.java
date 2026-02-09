package com.gitty.api.dto.organization;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record CreateOrganizationRequest(
        @NotBlank(message = "Organization name is required")
        @Size(min = 1, max = 100, message = "Organization name must be between 1 and 100 characters")
        String name,

        @Size(max = 255, message = "Display name must not exceed 255 characters")
        String displayName,

        String description
) {
}
