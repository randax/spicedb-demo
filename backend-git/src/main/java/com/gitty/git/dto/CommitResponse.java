package com.gitty.git.dto;

import java.util.List;

public record CommitResponse(
        String sha,
        String message,
        String author,
        String authorEmail,
        String date,
        List<String> parentShas
) {
}
