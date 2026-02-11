package com.gitty.api.dto.playground;

import jakarta.validation.constraints.NotBlank;

public record ApplySchemaRequest(
        @NotBlank(message = "Schema content is required")
        String schemaContent,
        String name,
        String description
) {}
