package com.gitty.api.exception;

public class ForbiddenException extends RuntimeException {

    private final String permission;
    private final String resourceType;
    private final String resourceId;
    private final String educationalHint;

    public ForbiddenException(String message, String educationalHint) {
        super(message);
        this.permission = null;
        this.resourceType = null;
        this.resourceId = null;
        this.educationalHint = educationalHint;
    }

    public ForbiddenException(String message, String permission, String resourceType, String resourceId, String educationalHint) {
        super(message);
        this.permission = permission;
        this.resourceType = resourceType;
        this.resourceId = resourceId;
        this.educationalHint = educationalHint;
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

    public String getEducationalHint() {
        return educationalHint;
    }
}
