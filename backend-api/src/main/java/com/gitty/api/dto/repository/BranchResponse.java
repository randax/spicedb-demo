package com.gitty.api.dto.repository;

public record BranchResponse(
        String name,
        String commitSha,
        boolean isDefault
) {
}
