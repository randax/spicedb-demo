package com.gitty.api.dto.repository;

import java.util.UUID;

public record RepositoryTeamCandidateResponse(
        UUID id,
        String name
) {
}
