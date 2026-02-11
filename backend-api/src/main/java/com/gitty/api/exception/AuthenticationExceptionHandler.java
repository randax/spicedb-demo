package com.gitty.api.exception;

import com.gitty.api.dto.playground.ValidationError;
import com.gitty.api.spicedb.context.AuthorizationContext;
import com.gitty.api.spicedb.model.AuthorizationDecision;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.authentication.AuthenticationCredentialsNotFoundException;
import org.springframework.security.core.AuthenticationException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.server.ResponseStatusException;

import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@RestControllerAdvice
public class AuthenticationExceptionHandler {

    private static final Logger log = LoggerFactory.getLogger(AuthenticationExceptionHandler.class);

    @ExceptionHandler(AuthenticationException.class)
    public ResponseEntity<Map<String, Object>> handleAuthenticationException(AuthenticationException ex) {
        log.warn("Authentication failure: {}", ex.getMessage());
        return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(Map.of(
                "error", "unauthorized",
                "message", "Authentication failed. Please log in to access this resource.",
                "hint", "Use the OAuth2 login flow via /api/auth/login or provide a valid session cookie.",
                "timestamp", Instant.now().toString()));
    }

    @ExceptionHandler(AuthenticationCredentialsNotFoundException.class)
    public ResponseEntity<Map<String, Object>> handleCredentialsNotFound(AuthenticationCredentialsNotFoundException ex) {
        log.warn("Missing authentication credentials: {}", ex.getMessage());
        return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(Map.of(
                "error", "unauthorized",
                "message", ex.getMessage(),
                "hint", "Ensure you are logged in and your session has not expired.",
                "timestamp", Instant.now().toString()));
    }

    @ExceptionHandler(AccessDeniedException.class)
    public ResponseEntity<Map<String, Object>> handleAccessDenied(AccessDeniedException ex) {
        log.warn("Access denied: {}", ex.getMessage());
        return ResponseEntity.status(HttpStatus.FORBIDDEN).body(Map.of(
                "error", "forbidden",
                "message", "You do not have permission to perform this action.",
                "hint", "Check your role and permissions. Contact an organization admin if you need access.",
                "timestamp", Instant.now().toString()));
    }

    @ExceptionHandler(RateLimitException.class)
    public ResponseEntity<Map<String, Object>> handleRateLimit(RateLimitException ex) {
        log.warn("Rate limit exceeded: {}", ex.getMessage());
        return ResponseEntity.status(HttpStatus.TOO_MANY_REQUESTS).body(Map.of(
                "error", "rate_limit_exceeded",
                "message", ex.getMessage(),
                "hint", "PAT creation is limited to 10 tokens per hour per user. Wait and try again later.",
                "timestamp", Instant.now().toString()));
    }

    @ExceptionHandler(ForbiddenException.class)
    public ResponseEntity<Map<String, Object>> handleForbidden(ForbiddenException ex) {
        log.warn("Permission denied: {}", ex.getMessage());
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("error", "forbidden");
        body.put("message", ex.getMessage());
        body.put("hint", ex.getEducationalHint());

        AuthorizationDecision lastCheck = AuthorizationContext.getLastCheck();
        if (lastCheck != null) {
            body.put("spicedb_check", lastCheck.getCheckDescription());
            body.put("spicedb_result", lastCheck.isAllowed() ? "allowed" : "denied");
            body.put("spicedb_reason", lastCheck.getReason());
        }

        body.put("timestamp", Instant.now().toString());
        return ResponseEntity.status(HttpStatus.FORBIDDEN).body(body);
    }

    @ExceptionHandler(NotFoundException.class)
    public ResponseEntity<Map<String, Object>> handleNotFound(NotFoundException ex) {
        log.warn("Resource not found: {}", ex.getMessage());
        return ResponseEntity.status(HttpStatus.NOT_FOUND).body(Map.of(
                "error", "not_found",
                "message", ex.getMessage(),
                "timestamp", Instant.now().toString()));
    }

    @ExceptionHandler(ConflictException.class)
    public ResponseEntity<Map<String, Object>> handleConflict(ConflictException ex) {
        log.warn("Conflict: {}", ex.getMessage());
        return ResponseEntity.status(HttpStatus.CONFLICT).body(Map.of(
                "error", "conflict",
                "message", ex.getMessage(),
                "conflicting_field", ex.getConflictingField(),
                "timestamp", Instant.now().toString()));
    }

    @ExceptionHandler(BranchProtectionException.class)
    public ResponseEntity<Map<String, Object>> handleBranchProtection(BranchProtectionException ex) {
        log.warn("Branch protection rule violation: {}", ex.getMessage());
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("error", "branch_protection_violation");
        body.put("message", ex.getMessage());
        body.put("rule", ex.getRule());
        body.put("requirement", ex.getRequirement());
        body.put("current_state", ex.getCurrentState());
        body.put("hint", "Satisfy the branch protection requirements before merging. "
                + "Check the 'requirement' and 'current_state' fields for details.");
        body.put("timestamp", Instant.now().toString());
        return ResponseEntity.status(HttpStatus.UNPROCESSABLE_ENTITY).body(body);
    }

    @ExceptionHandler(SchemaValidationException.class)
    public ResponseEntity<Map<String, Object>> handleSchemaValidation(SchemaValidationException ex) {
        log.warn("Schema validation failed: {}", ex.getMessage());
        List<Map<String, Object>> errors = ex.getValidationErrors().stream()
                .map(e -> {
                    Map<String, Object> errorMap = new LinkedHashMap<>();
                    if (e.line() != null) errorMap.put("line", e.line());
                    if (e.column() != null) errorMap.put("column", e.column());
                    errorMap.put("message", e.message());
                    return errorMap;
                })
                .toList();
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("error", "schema_validation_failed");
        body.put("message", ex.getMessage());
        body.put("validationErrors", errors);
        body.put("timestamp", Instant.now().toString());
        return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(body);
    }

    @ExceptionHandler(ResponseStatusException.class)
    public ResponseEntity<Map<String, Object>> handleResponseStatus(ResponseStatusException ex) {
        return ResponseEntity.status(ex.getStatusCode()).body(Map.of(
                "error", ex.getStatusCode().toString(),
                "message", ex.getReason() != null ? ex.getReason() : "An error occurred.",
                "timestamp", Instant.now().toString()));
    }
}
