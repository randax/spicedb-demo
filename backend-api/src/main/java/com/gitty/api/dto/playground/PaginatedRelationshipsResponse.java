package com.gitty.api.dto.playground;

import java.util.List;

public record PaginatedRelationshipsResponse(
        List<RelationshipResponse> items,
        int total,
        int page,
        int size
) {}
