package com.gitty.api.dto.repository;

public record FileContentResponse(
        String path,
        String content,
        long size,
        String encoding,
        boolean binary
) {
}
