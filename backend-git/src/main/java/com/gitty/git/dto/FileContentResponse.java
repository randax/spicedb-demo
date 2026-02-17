package com.gitty.git.dto;

public record FileContentResponse(
        String path,
        String content,
        long size,
        String encoding
) {
}
