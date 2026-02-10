package com.gitty.api.dto.repository;

import jakarta.validation.constraints.NotNull;

import java.util.UUID;

public record GrantUserAccessRequest(
        @NotNull(message = "User ID is required")
        UUID userId,

        @NotNull(message = "Access level is required")
        AccessLevel accessLevel
) {
}
