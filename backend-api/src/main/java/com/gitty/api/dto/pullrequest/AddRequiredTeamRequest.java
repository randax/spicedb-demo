package com.gitty.api.dto.pullrequest;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;

import java.util.UUID;

public record AddRequiredTeamRequest(
        @NotNull(message = "Team ID is required")
        UUID teamId,

        @NotNull(message = "Required approvals count is required")
        @Min(value = 1, message = "Required approvals must be at least 1")
        Integer requiredApprovals
) {
}
