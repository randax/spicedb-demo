package com.gitty.api.exception;

public class BranchProtectionException extends RuntimeException {

    private final String rule;
    private final String requirement;
    private final String currentState;

    public BranchProtectionException(String message, String rule, String requirement, String currentState) {
        super(message);
        this.rule = rule;
        this.requirement = requirement;
        this.currentState = currentState;
    }

    public String getRule() {
        return rule;
    }

    public String getRequirement() {
        return requirement;
    }

    public String getCurrentState() {
        return currentState;
    }
}
