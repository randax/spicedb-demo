package com.gitty.api.dto.repository;

import jakarta.validation.constraints.NotNull;

import java.util.UUID;

public record GrantTeamAccessRequest(
        @NotNull(message = "Team ID is required")
        UUID teamId,

        @NotNull(message = "Access level is required")
        AccessLevel accessLevel
) {
}
