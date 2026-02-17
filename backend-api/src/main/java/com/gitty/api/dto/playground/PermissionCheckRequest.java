package com.gitty.api.dto.playground;

import jakarta.validation.constraints.NotBlank;

public record PermissionCheckRequest(
        @NotBlank String subject,
        @NotBlank String permission,
        @NotBlank String resource
) {}
