package com.gitty.api.controller;

import com.gitty.api.dto.team.CreateTeamRequest;
import com.gitty.api.dto.team.TeamResponse;
import com.gitty.api.dto.team.UpdateTeamRequest;
import com.gitty.api.entity.User;
import com.gitty.api.security.SecurityContextHelper;
import com.gitty.api.service.TeamService;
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
public class TeamController {

    private static final Logger log = LoggerFactory.getLogger(TeamController.class);

    private final TeamService teamService;

    public TeamController(TeamService teamService) {
        this.teamService = teamService;
    }

    @PostMapping("/organizations/{orgId}/teams")
    public ResponseEntity<TeamResponse> createTeam(
            @PathVariable UUID orgId,
            @Valid @RequestBody CreateTeamRequest request) {
        User user = SecurityContextHelper.getCurrentUser();
        log.info("POST /api/organizations/{}/teams - user={}, name={}", orgId, user.getId(), request.name());

        TeamResponse response = teamService.createTeam(user, orgId, request);
        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }

    @GetMapping("/organizations/{orgId}/teams")
    public ResponseEntity<List<TeamResponse>> listOrganizationTeams(@PathVariable UUID orgId) {
        User user = SecurityContextHelper.getCurrentUser();
        log.debug("GET /api/organizations/{}/teams - user={}", orgId, user.getId());

        List<TeamResponse> response = teamService.listOrganizationTeams(user, orgId);
        return ResponseEntity.ok(response);
    }

    @GetMapping("/teams/{teamId}")
    public ResponseEntity<TeamResponse> getTeam(@PathVariable UUID teamId) {
        User user = SecurityContextHelper.getCurrentUser();
        log.debug("GET /api/teams/{} - user={}", teamId, user.getId());

        TeamResponse response = teamService.getTeam(user, teamId);
        return ResponseEntity.ok(response);
    }

    @PatchMapping("/teams/{teamId}")
    public ResponseEntity<TeamResponse> updateTeam(
            @PathVariable UUID teamId,
            @Valid @RequestBody UpdateTeamRequest request) {
        User user = SecurityContextHelper.getCurrentUser();
        log.info("PATCH /api/teams/{} - user={}", teamId, user.getId());

        TeamResponse response = teamService.updateTeam(user, teamId, request);
        return ResponseEntity.ok(response);
    }

    @DeleteMapping("/teams/{teamId}")
    public ResponseEntity<Void> deleteTeam(@PathVariable UUID teamId) {
        User user = SecurityContextHelper.getCurrentUser();
        log.info("DELETE /api/teams/{} - user={}", teamId, user.getId());

        teamService.deleteTeam(user, teamId);
        return ResponseEntity.noContent().build();
    }
}
