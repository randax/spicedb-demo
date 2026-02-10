package com.gitty.api.dto.pullrequest;

import com.gitty.api.entity.PRReviewStatus;
import com.gitty.api.entity.PullRequest;
import com.gitty.api.entity.PullRequestStatus;

import java.time.Instant;
import java.util.UUID;

public record PullRequestResponse(
        UUID id,
        UUID repositoryId,
        Integer prNumber,
        String title,
        String description,
        UUID authorId,
        String authorUsername,
        String baseBranch,
        String headBranch,
        PullRequestStatus status,
        Instant mergedAt,
        UUID mergedById,
        String mergedByUsername,
        Instant createdAt,
        Instant updatedAt,
        long reviewCount,
        long approvalCount
) {
    public static PullRequestResponse fromEntity(PullRequest pr) {
        long reviewCount = pr.getReviews() != null ? pr.getReviews().size() : 0;
        long approvalCount = pr.getReviews() != null
                ? pr.getReviews().stream().filter(r -> r.getStatus() == PRReviewStatus.approved).count()
                : 0;

        return new PullRequestResponse(
                pr.getId(),
                pr.getRepository().getId(),
                pr.getPrNumber(),
                pr.getTitle(),
                pr.getDescription(),
                pr.getAuthor().getId(),
                pr.getAuthor().getUsername(),
                pr.getBaseBranch(),
                pr.getHeadBranch(),
                pr.getStatus(),
                pr.getMergedAt(),
                pr.getMergedBy() != null ? pr.getMergedBy().getId() : null,
                pr.getMergedBy() != null ? pr.getMergedBy().getUsername() : null,
                pr.getCreatedAt(),
                pr.getUpdatedAt(),
                reviewCount,
                approvalCount
        );
    }
}
