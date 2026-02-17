package com.gitty.api.controller;

import com.gitty.api.dto.pullrequest.*;
import com.gitty.api.entity.User;
import com.gitty.api.security.SecurityContextHelper;
import com.gitty.api.service.BranchProtectionService;
import jakarta.validation.Valid;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api")
public class BranchProtectionController {

    private static final Logger log = LoggerFactory.getLogger(BranchProtectionController.class);
    private final BranchProtectionService branchProtectionService;

    public BranchProtectionController(BranchProtectionService branchProtectionService) {
        this.branchProtectionService = branchProtectionService;
    }

    @PostMapping("/repositories/{repoId}/branch-protection")
    public ResponseEntity<BranchProtectionResponse> createRule(
            @PathVariable UUID repoId,
            @Valid @RequestBody CreateBranchProtectionRequest request) {
        User user = SecurityContextHelper.getCurrentUser();
        log.info("POST /api/repositories/{}/branch-protection - user={}, pattern={}",
                repoId, user.getId(), request.branchPattern());

        BranchProtectionResponse response = branchProtectionService.createRule(user, repoId, request);
        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }

    @GetMapping("/branch-protection/{ruleId}")
    public ResponseEntity<BranchProtectionResponse> getRule(@PathVariable UUID ruleId) {
        User user = SecurityContextHelper.getCurrentUser();
        log.debug("GET /api/branch-protection/{} - user={}", ruleId, user.getId());

        BranchProtectionResponse response = branchProtectionService.getRule(user, ruleId);
        return ResponseEntity.ok(response);
    }

    @GetMapping("/repositories/{repoId}/branch-protection")
    public ResponseEntity<List<BranchProtectionResponse>> listRules(@PathVariable UUID repoId) {
        User user = SecurityContextHelper.getCurrentUser();
        log.debug("GET /api/repositories/{}/branch-protection - user={}", repoId, user.getId());

        List<BranchProtectionResponse> response = branchProtectionService.listRules(user, repoId);
        return ResponseEntity.ok(response);
    }

    @PatchMapping("/branch-protection/{ruleId}")
    public ResponseEntity<BranchProtectionResponse> updateRule(
            @PathVariable UUID ruleId,
            @Valid @RequestBody UpdateBranchProtectionRequest request) {
        User user = SecurityContextHelper.getCurrentUser();
        log.info("PATCH /api/branch-protection/{} - user={}", ruleId, user.getId());

        BranchProtectionResponse response = branchProtectionService.updateRule(user, ruleId, request);
        return ResponseEntity.ok(response);
    }

    @DeleteMapping("/branch-protection/{ruleId}")
    public ResponseEntity<Void> deleteRule(@PathVariable UUID ruleId) {
        User user = SecurityContextHelper.getCurrentUser();
        log.info("DELETE /api/branch-protection/{} - user={}", ruleId, user.getId());

        branchProtectionService.deleteRule(user, ruleId);
        return ResponseEntity.noContent().build();
    }

    @PostMapping("/branch-protection/{ruleId}/required-teams")
    public ResponseEntity<RequiredReviewerTeamResponse> addRequiredTeam(
            @PathVariable UUID ruleId,
            @Valid @RequestBody AddRequiredTeamRequest request) {
        User user = SecurityContextHelper.getCurrentUser();
        log.info("POST /api/branch-protection/{}/required-teams - user={}, teamId={}",
                ruleId, user.getId(), request.teamId());

        RequiredReviewerTeamResponse response = branchProtectionService.addRequiredTeam(user, ruleId, request);
        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }

    @DeleteMapping("/branch-protection/{ruleId}/required-teams/{teamId}")
    public ResponseEntity<Void> removeRequiredTeam(
            @PathVariable UUID ruleId,
            @PathVariable UUID teamId) {
        User user = SecurityContextHelper.getCurrentUser();
        log.info("DELETE /api/branch-protection/{}/required-teams/{} - user={}", ruleId, teamId, user.getId());

        branchProtectionService.removeRequiredTeam(user, ruleId, teamId);
        return ResponseEntity.noContent().build();
    }
}
