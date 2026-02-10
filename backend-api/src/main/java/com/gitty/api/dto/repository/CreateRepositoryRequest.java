package com.gitty.api.dto.repository;

import com.gitty.api.entity.RepositoryVisibility;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record CreateRepositoryRequest(
        @NotBlank(message = "Repository name is required")
        @Size(min = 1, max = 100, message = "Repository name must be between 1 and 100 characters")
        String name,

        String description,

        @NotNull(message = "Visibility is required")
        RepositoryVisibility visibility,

        boolean initializeWithReadme
) {
    public CreateRepositoryRequest {
        if (visibility == null) {
            visibility = RepositoryVisibility.PUBLIC;
        }
    }
}
