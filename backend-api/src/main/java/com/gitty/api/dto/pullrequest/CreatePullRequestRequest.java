package com.gitty.api.dto.pullrequest;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

import java.util.List;
import java.util.UUID;

public record CreatePullRequestRequest(
        @NotBlank(message = "Title is required")
        @Size(max = 500, message = "Title must not exceed 500 characters")
        String title,

        String description,

        @NotBlank(message = "Base branch is required")
        String baseBranch,

        @NotBlank(message = "Head branch is required")
        String headBranch,

        List<UUID> reviewerIds
) {
}
