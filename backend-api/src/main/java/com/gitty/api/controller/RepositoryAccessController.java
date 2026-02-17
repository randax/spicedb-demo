package com.gitty.api.controller;

import com.gitty.api.dto.repository.GrantTeamAccessRequest;
import com.gitty.api.dto.repository.GrantUserAccessRequest;
import com.gitty.api.dto.repository.RepositoryAccessResponse;
import com.gitty.api.dto.repository.RepositoryTeamCandidateResponse;
import com.gitty.api.entity.User;
import com.gitty.api.security.SecurityContextHelper;
import com.gitty.api.service.RepositoryAccessService;
import jakarta.validation.Valid;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/repositories/{repoId}/access")
public class RepositoryAccessController {

    private static final Logger log = LoggerFactory.getLogger(RepositoryAccessController.class);

    private final RepositoryAccessService repositoryAccessService;

    public RepositoryAccessController(RepositoryAccessService repositoryAccessService) {
        this.repositoryAccessService = repositoryAccessService;
    }

    @PostMapping("/teams")
    public ResponseEntity<Void> grantTeamAccess(
            @PathVariable UUID repoId,
            @Valid @RequestBody GrantTeamAccessRequest request) {
        User user = SecurityContextHelper.getCurrentUser();
        log.info("POST /api/repositories/{}/access/teams - user={}, teamId={}, accessLevel={}",
                repoId, user.getId(), request.teamId(), request.accessLevel());

        repositoryAccessService.grantTeamAccess(user, repoId, request);
        return ResponseEntity.ok().build();
    }

    @PostMapping("/users")
    public ResponseEntity<Void> grantUserAccess(
            @PathVariable UUID repoId,
            @Valid @RequestBody GrantUserAccessRequest request) {
        User user = SecurityContextHelper.getCurrentUser();
        log.info("POST /api/repositories/{}/access/users - user={}, targetUserId={}, accessLevel={}",
                repoId, user.getId(), request.userId(), request.accessLevel());

        repositoryAccessService.grantUserAccess(user, repoId, request);
        return ResponseEntity.ok().build();
    }

    @GetMapping
    public ResponseEntity<List<RepositoryAccessResponse>> listAccess(@PathVariable UUID repoId) {
        User user = SecurityContextHelper.getCurrentUser();
        log.debug("GET /api/repositories/{}/access - user={}", repoId, user.getId());

        List<RepositoryAccessResponse> accessList = repositoryAccessService.listAccess(user, repoId);
        return ResponseEntity.ok(accessList);
    }

    @GetMapping("/teams")
    public ResponseEntity<List<RepositoryTeamCandidateResponse>> listGrantableTeams(@PathVariable UUID repoId) {
        User user = SecurityContextHelper.getCurrentUser();
        log.debug("GET /api/repositories/{}/access/teams - user={}", repoId, user.getId());

        List<RepositoryTeamCandidateResponse> teams = repositoryAccessService.listGrantableTeams(user, repoId);
        return ResponseEntity.ok(teams);
    }

    @DeleteMapping("/teams/{teamId}")
    public ResponseEntity<Void> revokeTeamAccess(
            @PathVariable UUID repoId,
            @PathVariable UUID teamId) {
        User user = SecurityContextHelper.getCurrentUser();
        log.info("DELETE /api/repositories/{}/access/teams/{} - user={}", repoId, teamId, user.getId());

        repositoryAccessService.revokeTeamAccess(user, repoId, teamId);
        return ResponseEntity.noContent().build();
    }

    @DeleteMapping("/users/{userId}")
    public ResponseEntity<Void> revokeUserAccess(
            @PathVariable UUID repoId,
            @PathVariable UUID userId) {
        User user = SecurityContextHelper.getCurrentUser();
        log.info("DELETE /api/repositories/{}/access/users/{} - user={}", repoId, userId, user.getId());

        repositoryAccessService.revokeUserAccess(user, repoId, userId);
        return ResponseEntity.noContent().build();
    }
}
