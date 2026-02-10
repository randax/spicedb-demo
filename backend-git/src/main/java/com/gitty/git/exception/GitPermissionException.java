package com.gitty.git.exception;

import com.gitty.git.spicedb.model.AuthorizationDecision;

public class GitPermissionException extends RuntimeException {

    private final String userId;
    private final String permission;
    private final String resourceType;
    private final String resourceId;
    private final String reason;

    public GitPermissionException(AuthorizationDecision decision) {
        super("Permission denied: " + decision.getCheckDescription());
        this.userId = decision.getSubjectId();
        this.permission = decision.getPermission();
        this.resourceType = decision.getResourceType();
        this.resourceId = decision.getResourceId();
        this.reason = decision.getDenialReason();
    }

    public GitPermissionException(String userId, String permission, String resourceType, String resourceId, String reason) {
        super("Permission denied: user:" + userId + " cannot " + permission + " " + resourceType + ":" + resourceId);
        this.userId = userId;
        this.permission = permission;
        this.resourceType = resourceType;
        this.resourceId = resourceId;
        this.reason = reason;
    }

    public String getGitClientMessage() {
        return "ERROR: Permission denied.\n" +
                "\n" +
                "You do not have permission to " + permission + " this " + resourceType + ".\n" +
                "\n" +
                "Permission check: user:" + userId + " -> " + permission + " -> " + resourceType + ":" + resourceId + "\n" +
                "Result: DENIED\n" +
                "Reason: " + reason + "\n" +
                "\n" +
                "To gain access:\n" +
                "  - Contact the repository administrator\n" +
                "  - Request to be added to a team with " + permission + " access\n" +
                "  - Check your team memberships at: http://localhost:3000/settings/teams\n";
    }

    public String getUserId() {
        return userId;
    }

    public String getPermission() {
        return permission;
    }

    public String getResourceType() {
        return resourceType;
    }

    public String getResourceId() {
        return resourceId;
    }

    public String getReason() {
        return reason;
    }
}
