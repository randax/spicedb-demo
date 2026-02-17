package com.gitty.api.dto.pullrequest;

import com.gitty.api.entity.RequiredReviewerTeam;

import java.util.UUID;

public record RequiredReviewerTeamResponse(
        UUID id,
        UUID teamId,
        String teamName,
        Integer requiredApprovals
) {
    public static RequiredReviewerTeamResponse fromEntity(RequiredReviewerTeam team) {
        return new RequiredReviewerTeamResponse(
                team.getId(),
                team.getTeam().getId(),
                team.getTeam().getName(),
                team.getRequiredApprovals()
        );
    }
}
