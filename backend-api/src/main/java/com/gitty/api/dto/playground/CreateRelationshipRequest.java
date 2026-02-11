package com.gitty.api.dto.playground;

import jakarta.validation.constraints.NotBlank;

public record CreateRelationshipRequest(
        @NotBlank String resourceType,
        @NotBlank String resourceId,
        @NotBlank String relation,
        @NotBlank String subjectType,
        @NotBlank String subjectId,
        String subjectRelation
) {}
