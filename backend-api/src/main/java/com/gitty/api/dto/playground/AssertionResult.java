package com.gitty.api.dto.playground;

public record AssertionResult(
        AssertionResponse assertion,
        boolean passed,
        boolean actualResult,
        boolean expectedResult,
        String reason
) {}
