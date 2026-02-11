package com.gitty.api.dto.playground;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record SaveSchemaVersionRequest(
        @NotBlank @Size(max = 200) String name,
        @Size(max = 1000) String description
) {}
