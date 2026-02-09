package com.gitty.api.dto.user;

import jakarta.validation.constraints.Size;

public record UpdateUserRequest(
        @Size(max = 255, message = "Display name must be 255 characters or fewer")
        String displayName,

        @Size(max = 500, message = "Avatar URL must be 500 characters or fewer")
        String avatarUrl
) {
}
