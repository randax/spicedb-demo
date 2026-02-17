package com.gitty.git.dto;

import jakarta.validation.constraints.NotBlank;

public record CreateBranchRequest(
        @NotBlank String name,
        @NotBlank String fromRef
) {
}
