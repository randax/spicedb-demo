package com.gitty.api.controller;

import com.gitty.api.dto.auth.ErrorResponse;
import com.gitty.api.dto.auth.UserInfoResponse;
import com.gitty.api.security.UserPrincipal;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/auth")
public class AuthController {

    private static final Logger log = LoggerFactory.getLogger(AuthController.class);

    @GetMapping("/me")
    public ResponseEntity<?> getCurrentUser(Authentication authentication) {
        if (authentication == null || !authentication.isAuthenticated()
                || "anonymousUser".equals(authentication.getPrincipal())) {
            return ResponseEntity.status(401).body(new ErrorResponse(
                    "unauthorized",
                    "You are not logged in.",
                    "Use the OAuth2 login flow to authenticate. Redirect to /oauth2/authorization/zitadel to begin."));
        }

        if (authentication.getPrincipal() instanceof UserPrincipal principal) {
            var user = principal.getUser();
            log.debug("Returning user info for: {}", user.getUsername());
            return ResponseEntity.ok(new UserInfoResponse(
                    user.getId(),
                    user.getUsername(),
                    user.getEmail(),
                    user.getDisplayName(),
                    user.getAvatarUrl()));
        }

        return ResponseEntity.status(401).body(new ErrorResponse(
                "unauthorized",
                "Unable to determine user identity.",
                "Please log in again."));
    }

    @GetMapping("/logged-out")
    public ResponseEntity<?> loggedOut() {
        return ResponseEntity.ok(new ErrorResponse(
                "success",
                "You have been successfully logged out.",
                "To log in again, visit /oauth2/authorization/zitadel."));
    }
}
