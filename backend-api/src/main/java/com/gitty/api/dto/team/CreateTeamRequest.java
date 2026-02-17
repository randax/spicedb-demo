package com.gitty.api.dto.team;

import com.gitty.api.entity.TeamPrivacy;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

import java.util.UUID;

public record CreateTeamRequest(
        @NotBlank(message = "Team name is required")
        @Size(min = 1, max = 100, message = "Team name must be between 1 and 100 characters")
        String name,

        String description,

        UUID parentTeamId,

        TeamPrivacy privacy
) {
}
