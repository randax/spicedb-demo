package com.gitty.git.spicedb.model;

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
    private String subjectId;
    private String permission;
    private String resourceType;
    private String resourceId;

    public boolean isAllowed() {
        return allowed;
    }

    public String getDenialReason() {
        return allowed ? "Permission granted" : reason;
    }

    public String getCheckDescription() {
        return "user:" + subjectId + " can " + permission + " " + resourceType + ":" + resourceId;
    }
}
