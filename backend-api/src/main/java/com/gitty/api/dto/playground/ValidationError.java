package com.gitty.api.dto.playground;

public record ValidationError(
        Integer line,
        Integer column,
        String message
) {}
