package com.gitty.api.dto.playground;

import java.util.List;

public record ValidationResultResponse(
        int totalAssertions,
        int passed,
        int failed,
        List<AssertionResult> results
) {}
