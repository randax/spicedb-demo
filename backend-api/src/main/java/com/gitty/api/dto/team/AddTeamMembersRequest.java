package com.gitty.api.dto.team;

import jakarta.validation.constraints.NotEmpty;

import java.util.List;
import java.util.UUID;

public record AddTeamMembersRequest(
        @NotEmpty(message = "At least one user ID is required")
        List<UUID> userIds
) {
}
