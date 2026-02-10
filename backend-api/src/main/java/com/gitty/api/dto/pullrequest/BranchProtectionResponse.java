package com.gitty.api.dto.pullrequest;

import com.gitty.api.entity.BranchProtectionRule;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

public record BranchProtectionResponse(
        UUID id,
        UUID repositoryId,
        String branchPattern,
        Boolean requirePullRequest,
        Integer requiredApprovals,
        Boolean requireCodeOwnerApproval,
        Boolean requireStatusChecks,
        List<RequiredReviewerTeamResponse> requiredReviewerTeams,
        Instant createdAt,
        Instant updatedAt
) {
    public static BranchProtectionResponse fromEntity(BranchProtectionRule rule) {
        List<RequiredReviewerTeamResponse> teams = rule.getRequiredReviewerTeams() != null
                ? rule.getRequiredReviewerTeams().stream()
                .map(RequiredReviewerTeamResponse::fromEntity)
                .toList()
                : List.of();

        return new BranchProtectionResponse(
                rule.getId(),
                rule.getRepository().getId(),
                rule.getBranchPattern(),
                rule.getRequirePullRequest(),
                rule.getRequiredApprovals(),
                rule.getRequireCodeOwnerApproval(),
                rule.getRequireStatusChecks(),
                teams,
                rule.getCreatedAt(),
                rule.getUpdatedAt()
        );
    }
}
