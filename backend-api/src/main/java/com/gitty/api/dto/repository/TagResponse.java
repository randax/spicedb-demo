package com.gitty.api.dto.repository;

public record TagResponse(
        String name,
        String commitSha,
        String message
) {
}
