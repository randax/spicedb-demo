package com.gitty.api.spicedb.context;

import com.gitty.api.spicedb.model.AuthorizationDecision;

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
