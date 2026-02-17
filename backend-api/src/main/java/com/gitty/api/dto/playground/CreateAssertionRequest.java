package com.gitty.api.dto.playground;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;

public record CreateAssertionRequest(
        @NotBlank @Pattern(regexp = "assertTrue|assertFalse") String assertionType,
        @NotBlank String subject,
        @NotBlank String permission,
        @NotBlank String resource,
        String description
) {}
