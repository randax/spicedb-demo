package com.gitty.api.dto.team;

import com.gitty.api.entity.Team;
import com.gitty.api.entity.TeamPrivacy;

import java.time.Instant;
import java.util.UUID;

public record TeamResponse(
        UUID id,
        UUID organizationId,
        String name,
        String description,
        TeamPrivacy privacy,
        UUID parentTeamId,
        Instant createdAt,
        Instant updatedAt
) {
    public static TeamResponse fromEntity(Team team) {
        return new TeamResponse(
                team.getId(),
                team.getOrganization().getId(),
                team.getName(),
                team.getDescription(),
                team.getPrivacy(),
                team.getParentTeam() != null ? team.getParentTeam().getId() : null,
                team.getCreatedAt(),
                team.getUpdatedAt()
        );
    }
}
