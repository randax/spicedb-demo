package com.gitty.api.dto.playground;

public record RelationshipResponse(
        String id,
        String resourceType,
        String resourceId,
        String resourceLabel,
        String relation,
        String subjectType,
        String subjectId,
        String subjectLabel,
        String subjectRelation
) {}
