package com.gitty.api.dto.playground;

import java.util.List;

public record SchemaValidationResponse(
        boolean valid,
        List<ValidationError> errors,
        List<String> warnings
) {}
