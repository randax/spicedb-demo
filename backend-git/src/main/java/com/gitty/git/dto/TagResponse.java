package com.gitty.git.dto;

public record TagResponse(
        String name,
        String commitSha,
        String message
) {
}
