package com.gitty.api.dto.organization;

import com.gitty.api.entity.Organization;

import java.time.Instant;
import java.util.UUID;

public record OrganizationResponse(
        UUID id,
        String name,
        String displayName,
        String description,
        Instant createdAt,
        Instant updatedAt
) {
    public static OrganizationResponse fromEntity(Organization org) {
        return new OrganizationResponse(
                org.getId(),
                org.getName(),
                org.getDisplayName(),
                org.getDescription(),
                org.getCreatedAt(),
                org.getUpdatedAt()
        );
    }
}
