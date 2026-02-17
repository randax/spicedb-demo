package com.gitty.api.dto.repository;

import com.gitty.api.entity.Repository;
import com.gitty.api.entity.RepositoryVisibility;

import java.time.Instant;
import java.util.UUID;

public record RepositoryResponse(
        UUID id,
        UUID organizationId,
        String organizationName,
        String name,
        String description,
        RepositoryVisibility visibility,
        String defaultBranch,
        Instant createdAt,
        Instant updatedAt
) {
    public static RepositoryResponse fromEntity(Repository repo) {
        return new RepositoryResponse(
                repo.getId(),
                repo.getOrganization().getId(),
                repo.getOrganization().getName(),
                repo.getName(),
                repo.getDescription(),
                repo.getVisibility(),
                repo.getDefaultBranch(),
                repo.getCreatedAt(),
                repo.getUpdatedAt()
        );
    }
}
