package com.gitty.api.dto.auth;

import java.time.Instant;

public record ErrorResponse(
        String error,
        String message,
        String hint,
        Instant timestamp
) {
    public ErrorResponse(String error, String message, String hint) {
        this(error, message, hint, Instant.now());
    }
}
