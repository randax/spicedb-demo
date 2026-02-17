package com.gitty.git.exception;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.core.AuthenticationException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

@RestControllerAdvice
public class GlobalExceptionHandler {

    private static final Logger log = LoggerFactory.getLogger(GlobalExceptionHandler.class);

    @ExceptionHandler(AuthenticationException.class)
    public ResponseEntity<String> handleAuthenticationException(AuthenticationException ex) {
        log.warn("Git authentication failure: {}", ex.getMessage());
        return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                .contentType(MediaType.TEXT_PLAIN)
                .body("Authentication failed: " + ex.getMessage() + "\n" +
                      "Use a Personal Access Token (PAT) as your password for git operations.\n" +
                      "Generate a token at: http://localhost:3000/settings/tokens\n");
    }

    @ExceptionHandler(BadCredentialsException.class)
    public ResponseEntity<String> handleBadCredentials(BadCredentialsException ex) {
        log.warn("Git bad credentials: {}", ex.getMessage());
        return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                .contentType(MediaType.TEXT_PLAIN)
                .body("Invalid credentials: " + ex.getMessage() + "\n" +
                      "Ensure you are using a valid, non-revoked Personal Access Token.\n");
    }

    @ExceptionHandler(GitPermissionException.class)
    public ResponseEntity<String> handleGitPermissionException(GitPermissionException ex) {
        log.warn("Git permission denied: user={}, permission={}, resource={}:{}",
                ex.getUserId(), ex.getPermission(), ex.getResourceType(), ex.getResourceId());
        return ResponseEntity.status(HttpStatus.FORBIDDEN)
                .contentType(MediaType.TEXT_PLAIN)
                .body(ex.getGitClientMessage());
    }

    @ExceptionHandler(GitOperationException.class)
    public ResponseEntity<String> handleGitOperationException(GitOperationException ex) {
        log.error("Git operation failed: {}", ex.getMessage(), ex);
        return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                .contentType(MediaType.TEXT_PLAIN)
                .body(ex.getGitClientMessage());
    }
}
