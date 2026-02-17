package com.gitty.git.dto;

import jakarta.validation.constraints.NotBlank;

public record CreateFileRequest(
        @NotBlank String path,
        @NotBlank String content,
        @NotBlank String message,
        @NotBlank String branch
) {
}
