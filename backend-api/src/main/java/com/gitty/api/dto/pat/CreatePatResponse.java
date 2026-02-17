package com.gitty.api.dto.pat;

import java.util.UUID;

public record CreatePatResponse(
        UUID id,
        String name,
        String token
) {
}
