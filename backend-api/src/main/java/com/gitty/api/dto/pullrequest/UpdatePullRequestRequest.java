package com.gitty.api.dto.pullrequest;

import jakarta.validation.constraints.Size;

public record UpdatePullRequestRequest(
        @Size(max = 500, message = "Title must not exceed 500 characters")
        String title,

        String description
) {
}
