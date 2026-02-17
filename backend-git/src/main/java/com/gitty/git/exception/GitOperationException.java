package com.gitty.git.exception;

public class GitOperationException extends RuntimeException {

    private final String operationType;
    private final String details;

    public GitOperationException(String operationType, String details) {
        super("Git operation failed: " + operationType + " - " + details);
        this.operationType = operationType;
        this.details = details;
    }

    public GitOperationException(String operationType, String details, Throwable cause) {
        super("Git operation failed: " + operationType + " - " + details, cause);
        this.operationType = operationType;
        this.details = details;
    }

    public String getGitClientMessage() {
        return "ERROR: Git operation failed.\n" +
                "\n" +
                "Operation: " + operationType + "\n" +
                "Details: " + details + "\n" +
                "\n" +
                "If this problem persists, contact your repository administrator.\n";
    }

    public String getOperationType() {
        return operationType;
    }

    public String getDetails() {
        return details;
    }
}
