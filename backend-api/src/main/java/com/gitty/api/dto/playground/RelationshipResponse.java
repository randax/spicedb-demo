package com.gitty.api.dto.playground;

public record RelationshipResponse(
        String id,
        String resourceType,
        String resourceId,
        String relation,
        String subjectType,
        String subjectId,
        String subjectRelation
) {}
