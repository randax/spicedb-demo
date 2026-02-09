package com.gitty.api.dto.team;

import com.gitty.api.entity.TeamPrivacy;
import jakarta.validation.constraints.Size;

import java.util.UUID;

public record UpdateTeamRequest(
        @Size(max = 100, message = "Team name must not exceed 100 characters")
        String name,

        String description,

        UUID parentTeamId,

        TeamPrivacy privacy
) {
}
