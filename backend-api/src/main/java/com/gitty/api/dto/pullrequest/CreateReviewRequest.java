package com.gitty.api.dto.pullrequest;

import com.gitty.api.entity.PRReviewStatus;
import jakarta.validation.constraints.NotNull;

public record CreateReviewRequest(
        @NotNull(message = "Review status is required")
        PRReviewStatus status,

        String comment
) {
}
