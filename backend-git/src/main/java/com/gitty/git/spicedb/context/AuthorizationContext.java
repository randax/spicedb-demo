package com.gitty.git.spicedb.context;

import com.gitty.git.spicedb.model.AuthorizationDecision;

public class AuthorizationContext {

    private static final ThreadLocal<AuthorizationDecision> lastCheck = new ThreadLocal<>();

    public static void setLastCheck(AuthorizationDecision decision) {
        lastCheck.set(decision);
    }

    public static AuthorizationDecision getLastCheck() {
        return lastCheck.get();
    }

    public static void clear() {
        lastCheck.remove();
    }
}
