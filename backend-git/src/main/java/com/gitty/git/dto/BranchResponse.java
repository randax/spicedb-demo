package com.gitty.git.dto;

public record BranchResponse(
        String name,
        String commitSha,
        boolean isDefault
) {
}
