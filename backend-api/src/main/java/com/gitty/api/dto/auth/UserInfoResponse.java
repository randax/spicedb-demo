package com.gitty.api.dto.auth;

import java.util.UUID;

public record UserInfoResponse(
        UUID id,
        String username,
        String email,
        String displayName,
        String avatarUrl
) {
}
