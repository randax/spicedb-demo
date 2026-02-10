package com.gitty.api.dto.pullrequest;

import com.gitty.api.entity.PRReview;
import com.gitty.api.entity.PRReviewStatus;

import java.time.Instant;
import java.util.UUID;

public record ReviewResponse(
        UUID id,
        UUID pullRequestId,
        UUID reviewerId,
        String reviewerUsername,
        PRReviewStatus status,
        String comment,
        Instant createdAt
) {
    public static ReviewResponse fromEntity(PRReview review) {
        return new ReviewResponse(
                review.getId(),
                review.getPullRequest().getId(),
                review.getReviewer().getId(),
                review.getReviewer().getUsername(),
                review.getStatus(),
                review.getComment(),
                review.getCreatedAt()
        );
    }
}
