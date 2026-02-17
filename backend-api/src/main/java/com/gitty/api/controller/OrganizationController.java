package com.gitty.api.controller;

import com.gitty.api.dto.organization.CreateOrganizationRequest;
import com.gitty.api.dto.organization.OrganizationResponse;
import com.gitty.api.dto.organization.UpdateOrganizationRequest;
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
@RequestMapping("/api/organizations")
public class OrganizationController {

    private static final Logger log = LoggerFactory.getLogger(OrganizationController.class);

    private final OrganizationService organizationService;

    public OrganizationController(OrganizationService organizationService) {
        this.organizationService = organizationService;
    }

    @PostMapping
    public ResponseEntity<OrganizationResponse> createOrganization(
            @Valid @RequestBody CreateOrganizationRequest request) {
        User user = SecurityContextHelper.getCurrentUser();
        log.info("POST /api/organizations - user={}, name={}", user.getId(), request.name());

        OrganizationResponse response = organizationService.createOrganization(user, request);
        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }

    @GetMapping
    public ResponseEntity<List<OrganizationResponse>> listOrganizations() {
        User user = SecurityContextHelper.getCurrentUser();
        log.debug("GET /api/organizations - user={}", user.getId());

        List<OrganizationResponse> response = organizationService.listUserOrganizations(user);
        return ResponseEntity.ok(response);
    }

    @GetMapping("/{orgId}")
    public ResponseEntity<OrganizationResponse> getOrganization(@PathVariable UUID orgId) {
        User user = SecurityContextHelper.getCurrentUser();
        log.debug("GET /api/organizations/{} - user={}", orgId, user.getId());

        OrganizationResponse response = organizationService.getOrganization(user, orgId);
        return ResponseEntity.ok(response);
    }

    @PatchMapping("/{orgId}")
    public ResponseEntity<OrganizationResponse> updateOrganization(
            @PathVariable UUID orgId,
            @Valid @RequestBody UpdateOrganizationRequest request) {
        User user = SecurityContextHelper.getCurrentUser();
        log.info("PATCH /api/organizations/{} - user={}", orgId, user.getId());

        OrganizationResponse response = organizationService.updateOrganization(user, orgId, request);
        return ResponseEntity.ok(response);
    }

    @DeleteMapping("/{orgId}")
    public ResponseEntity<Void> deleteOrganization(@PathVariable UUID orgId) {
        User user = SecurityContextHelper.getCurrentUser();
        log.info("DELETE /api/organizations/{} - user={}", orgId, user.getId());

        organizationService.deleteOrganization(user, orgId);
        return ResponseEntity.noContent().build();
    }
}
