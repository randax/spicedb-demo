package com.gitty.api.dto.pat;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record CreatePatRequest(
        @NotBlank(message = "Token name is required")
        @Size(min = 1, max = 255, message = "Token name must be between 1 and 255 characters")
        String name
) {
}
