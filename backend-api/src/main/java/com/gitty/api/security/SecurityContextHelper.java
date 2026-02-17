package com.gitty.api.security;

import com.gitty.api.entity.User;
import org.springframework.security.authentication.AuthenticationCredentialsNotFoundException;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;

import java.util.UUID;

public final class SecurityContextHelper {

    private SecurityContextHelper() {
    }

    public static UserPrincipal getCurrentUserPrincipal() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication == null || !authentication.isAuthenticated()) {
            throw new AuthenticationCredentialsNotFoundException(
                    "No authenticated user found. Please log in to access this resource.");
        }
        Object principal = authentication.getPrincipal();
        if (principal instanceof UserPrincipal userPrincipal) {
            return userPrincipal;
        }
        throw new AuthenticationCredentialsNotFoundException(
                "Unexpected authentication principal type. Please log in again.");
    }

    public static User getCurrentUser() {
        return getCurrentUserPrincipal().getUser();
    }

    public static UUID getCurrentUserId() {
        return getCurrentUserPrincipal().getUserId();
    }
}
