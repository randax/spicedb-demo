package com.gitty.api.controller;

import com.gitty.api.dto.pat.CreatePatRequest;
import com.gitty.api.dto.pat.CreatePatResponse;
import com.gitty.api.dto.pat.PatResponse;
import com.gitty.api.entity.User;
import com.gitty.api.security.SecurityContextHelper;
import com.gitty.api.service.PatRateLimiter;
import com.gitty.api.service.PatService;
import jakarta.validation.Valid;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/users/me/tokens")
public class PatController {

    private static final Logger log = LoggerFactory.getLogger(PatController.class);

    private final PatService patService;
    private final PatRateLimiter patRateLimiter;

    public PatController(PatService patService, PatRateLimiter patRateLimiter) {
        this.patService = patService;
        this.patRateLimiter = patRateLimiter;
    }

    @PostMapping
    public ResponseEntity<CreatePatResponse> createToken(@Valid @RequestBody CreatePatRequest request) {
        User user = SecurityContextHelper.getCurrentUser();
        patRateLimiter.checkRateLimit(user.getId());
        log.info("Creating PAT for user: userId={}, tokenName={}", user.getId(), request.name());

        PatService.PatCreationResult result = patService.createPat(user, request.name());

        return ResponseEntity.status(HttpStatus.CREATED).body(new CreatePatResponse(
                result.pat().getId(),
                result.pat().getName(),
                result.rawToken()));
    }

    @GetMapping
    public ResponseEntity<List<PatResponse>> listTokens() {
        UUID userId = SecurityContextHelper.getCurrentUserId();
        log.debug("Listing PATs for user: userId={}", userId);

        List<PatResponse> tokens = patService.listUserPats(userId).stream()
                .map(pat -> new PatResponse(
                        pat.getId(),
                        pat.getName(),
                        pat.getCreatedAt(),
                        pat.getLastUsedAt(),
                        pat.getRevokedAt()))
                .toList();

        return ResponseEntity.ok(tokens);
    }

    @DeleteMapping("/{tokenId}")
    public ResponseEntity<Void> revokeToken(@PathVariable UUID tokenId) {
        UUID userId = SecurityContextHelper.getCurrentUserId();
        log.info("Revoking PAT: tokenId={}, userId={}", tokenId, userId);

        patService.revokePat(tokenId, userId);
        return ResponseEntity.noContent().build();
    }
}
