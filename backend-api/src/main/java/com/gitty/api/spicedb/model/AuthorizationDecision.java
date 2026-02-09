package com.gitty.api.spicedb.model;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
public class AuthorizationDecision {

    private boolean allowed;
    private String reason;
    private long durationMs;

    public boolean isAllowed() {
        return allowed;
    }

    public String getDenialReason() {
        return allowed ? "Permission granted" : reason;
    }
}
