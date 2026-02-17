package com.gitty.api.dto.user;

import java.util.List;

public record UserSearchResponse(
        List<UserResponse> users,
        int total
) {
}
