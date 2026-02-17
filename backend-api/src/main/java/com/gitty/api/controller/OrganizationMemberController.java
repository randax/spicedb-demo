package com.gitty.api.controller;

import com.gitty.api.dto.organization.InviteMemberRequest;
import com.gitty.api.dto.organization.OrganizationMemberResponse;
import com.gitty.api.dto.organization.UpdateMemberRoleRequest;
import com.gitty.api.entity.User;
import com.gitty.api.security.SecurityContextHelper;
import com.gitty.api.service.OrganizationService;
import jakarta.validation.Valid;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/organizations/{orgId}/members")
public class OrganizationMemberController {

    private static final Logger log = LoggerFactory.getLogger(OrganizationMemberController.class);

    private final OrganizationService organizationService;

    public OrganizationMemberController(OrganizationService organizationService) {
        this.organizationService = organizationService;
    }

    @PostMapping
    public ResponseEntity<List<OrganizationMemberResponse>> inviteMembers(
            @PathVariable UUID orgId,
            @Valid @RequestBody InviteMemberRequest request) {
        User user = SecurityContextHelper.getCurrentUser();
        log.info("POST /api/organizations/{}/members - user={}, count={}",
                orgId, user.getId(), request.userIds().size());

        List<OrganizationMemberResponse> response = organizationService.inviteMembers(user, orgId, request);
        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }

    @GetMapping
    public ResponseEntity<List<OrganizationMemberResponse>> listMembers(@PathVariable UUID orgId) {
        User user = SecurityContextHelper.getCurrentUser();
        log.debug("GET /api/organizations/{}/members - user={}", orgId, user.getId());

        List<OrganizationMemberResponse> response = organizationService.listMembers(user, orgId);
        return ResponseEntity.ok(response);
    }

    @PatchMapping("/{userId}")
    public ResponseEntity<OrganizationMemberResponse> updateMemberRole(
            @PathVariable UUID orgId,
            @PathVariable UUID userId,
            @Valid @RequestBody UpdateMemberRoleRequest request) {
        User user = SecurityContextHelper.getCurrentUser();
        log.info("PATCH /api/organizations/{}/members/{} - user={}, role={}",
                orgId, userId, user.getId(), request.role());

        OrganizationMemberResponse response = organizationService.updateMemberRole(user, orgId, userId, request);
        return ResponseEntity.ok(response);
    }

    @DeleteMapping("/{userId}")
    public ResponseEntity<Void> removeMember(
            @PathVariable UUID orgId,
            @PathVariable UUID userId) {
        User user = SecurityContextHelper.getCurrentUser();
        log.info("DELETE /api/organizations/{}/members/{} - user={}", orgId, userId, user.getId());

        organizationService.removeMember(user, orgId, userId);
        return ResponseEntity.noContent().build();
    }
}
