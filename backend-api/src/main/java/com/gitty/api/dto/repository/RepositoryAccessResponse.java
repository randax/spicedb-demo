package com.gitty.api.dto.repository;

import java.util.UUID;

public record RepositoryAccessResponse(
        AccessType type,
        UUID id,
        String name,
        String accessLevel
) {
    public enum AccessType {
        TEAM,
        USER
    }
}
