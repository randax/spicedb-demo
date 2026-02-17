package com.gitty.api.dto.repository;

import com.gitty.api.entity.RepositoryVisibility;

public record UpdateRepositoryRequest(
        String description,
        RepositoryVisibility visibility,
        String defaultBranch
) {
}
