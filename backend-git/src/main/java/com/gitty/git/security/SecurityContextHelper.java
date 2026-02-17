package com.gitty.git.security;

import com.gitty.git.entity.User;
import org.springframework.security.authentication.AuthenticationCredentialsNotFoundException;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;

import java.util.UUID;

public final class SecurityContextHelper {

    private SecurityContextHelper() {
    }

    public static User getCurrentUser() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication == null || !authentication.isAuthenticated()) {
            throw new AuthenticationCredentialsNotFoundException(
                    "No authenticated user found. Use a Personal Access Token for git authentication.");
        }
        Object principal = authentication.getPrincipal();
        if (principal instanceof User user) {
            return user;
        }
        throw new AuthenticationCredentialsNotFoundException(
                "Unexpected authentication principal type.");
    }

    public static UUID getCurrentUserId() {
        return getCurrentUser().getId();
    }
}
