package com.gitty.api.dto.playground;

import java.util.List;

public record PermissionCheckResponse(
        boolean allowed,
        String reason,
        List<String> permissionPath,
        long durationMs
) {}
