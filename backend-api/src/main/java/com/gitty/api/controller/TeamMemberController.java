package com.gitty.api.controller;

import com.gitty.api.dto.team.AddTeamMembersRequest;
import com.gitty.api.dto.team.TeamMemberResponse;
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
@RequestMapping("/api/teams/{teamId}/members")
public class TeamMemberController {

    private static final Logger log = LoggerFactory.getLogger(TeamMemberController.class);

    private final TeamService teamService;

    public TeamMemberController(TeamService teamService) {
        this.teamService = teamService;
    }

    @PostMapping
    public ResponseEntity<List<TeamMemberResponse>> addMembers(
            @PathVariable UUID teamId,
            @Valid @RequestBody AddTeamMembersRequest request) {
        User user = SecurityContextHelper.getCurrentUser();
        log.info("POST /api/teams/{}/members - user={}, count={}",
                teamId, user.getId(), request.userIds().size());

        List<TeamMemberResponse> response = teamService.addMembers(user, teamId, request);
        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }

    @GetMapping
    public ResponseEntity<List<TeamMemberResponse>> listMembers(@PathVariable UUID teamId) {
        User user = SecurityContextHelper.getCurrentUser();
        log.debug("GET /api/teams/{}/members - user={}", teamId, user.getId());

        List<TeamMemberResponse> response = teamService.listMembers(user, teamId);
        return ResponseEntity.ok(response);
    }

    @DeleteMapping("/{userId}")
    public ResponseEntity<Void> removeMember(
            @PathVariable UUID teamId,
            @PathVariable UUID userId) {
        User user = SecurityContextHelper.getCurrentUser();
        log.info("DELETE /api/teams/{}/members/{} - user={}", teamId, userId, user.getId());

        teamService.removeMember(user, teamId, userId);
        return ResponseEntity.noContent().build();
    }
}
