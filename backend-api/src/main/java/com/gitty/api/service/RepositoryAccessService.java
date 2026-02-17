package com.gitty.api.service;

import com.gitty.api.dto.repository.*;
import com.gitty.api.entity.Repository;
import com.gitty.api.entity.Team;
import com.gitty.api.entity.User;
import com.gitty.api.exception.ConflictException;
import com.gitty.api.exception.ForbiddenException;
import com.gitty.api.exception.NotFoundException;
import com.gitty.api.repository.RepositoryRepository;
import com.gitty.api.repository.TeamRepository;
import com.gitty.api.repository.UserRepository;
import com.gitty.api.spicedb.model.AuthorizationDecision;
import com.gitty.api.spicedb.model.SpiceDBRelationship;
import com.gitty.api.spicedb.service.AuthorizationService;
import com.gitty.api.spicedb.service.RelationshipWriter;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import java.util.*;
import java.util.stream.Collectors;

@Service
public class RepositoryAccessService {

    private static final Logger log = LoggerFactory.getLogger(RepositoryAccessService.class);

    private static final Set<String> ACCESS_RELATIONS = Set.of("admin", "write", "read");

    private final RepositoryRepository repositoryRepository;
    private final TeamRepository teamRepository;
    private final UserRepository userRepository;
    private final AuthorizationService authorizationService;
    private final RelationshipWriter relationshipWriter;

    public RepositoryAccessService(RepositoryRepository repositoryRepository,
                                   TeamRepository teamRepository,
                                   UserRepository userRepository,
                                   AuthorizationService authorizationService,
                                   RelationshipWriter relationshipWriter) {
        this.repositoryRepository = repositoryRepository;
        this.teamRepository = teamRepository;
        this.userRepository = userRepository;
        this.authorizationService = authorizationService;
        this.relationshipWriter = relationshipWriter;
    }

    public void grantTeamAccess(User user, UUID repoId, GrantTeamAccessRequest request) {
        log.info("Granting team access: repoId={}, teamId={}, accessLevel={}, userId={}",
                repoId, request.teamId(), request.accessLevel(), user.getId());

        AuthorizationDecision decision = authorizationService.check(
                user.getId().toString(), "manage_access", "repository", repoId.toString());

        if (!decision.isAllowed()) {
            throw new ForbiddenException(
                    "You do not have permission to manage access for this repository.",
                    "manage_access", "repository", repoId.toString(),
                    "Only repository admins can grant access to other users.");
        }

        Repository repo = repositoryRepository.findById(repoId)
                .orElseThrow(() -> new NotFoundException(
                        "Repository not found: " + repoId,
                        "repository", repoId.toString()));

        Team team = teamRepository.findById(request.teamId())
                .orElseThrow(() -> new NotFoundException(
                        "Team not found: " + request.teamId(),
                        "team", request.teamId().toString()));

        // Validate team belongs to same organization as repository
        if (!team.getOrganization().getId().equals(repo.getOrganization().getId())) {
            throw new ConflictException(
                    "Team does not belong to the same organization as the repository.",
                    "teamId");
        }

        // Remove any existing access relations for this team
        removeExistingTeamAccess(repoId, request.teamId());

        // Write new access relationship: team#effective_member -> repository
        SpiceDBRelationship relationship = SpiceDBRelationship.builder()
                .subjectType("team")
                .subjectId(request.teamId().toString())
                .subjectRelation("effective_member")
                .relation(request.accessLevel().toRelation())
                .resourceType("repository")
                .resourceId(repoId.toString())
                .build();

        relationshipWriter.write(relationship);

        log.info("Team access granted: repoId={}, teamId={}, accessLevel={}",
                repoId, request.teamId(), request.accessLevel());
    }

    public void grantUserAccess(User user, UUID repoId, GrantUserAccessRequest request) {
        log.info("Granting user access: repoId={}, targetUserId={}, accessLevel={}, userId={}",
                repoId, request.userId(), request.accessLevel(), user.getId());

        AuthorizationDecision decision = authorizationService.check(
                user.getId().toString(), "manage_access", "repository", repoId.toString());

        if (!decision.isAllowed()) {
            throw new ForbiddenException(
                    "You do not have permission to manage access for this repository.",
                    "manage_access", "repository", repoId.toString(),
                    "Only repository admins can grant access to other users.");
        }

        repositoryRepository.findById(repoId)
                .orElseThrow(() -> new NotFoundException(
                        "Repository not found: " + repoId,
                        "repository", repoId.toString()));

        userRepository.findById(request.userId())
                .orElseThrow(() -> new NotFoundException(
                        "User not found: " + request.userId(),
                        "user", request.userId().toString()));

        // Remove any existing access relations for this user
        removeExistingUserAccess(repoId, request.userId());

        // Write new access relationship
        SpiceDBRelationship relationship = SpiceDBRelationship.builder()
                .subjectType("user")
                .subjectId(request.userId().toString())
                .relation(request.accessLevel().toRelation())
                .resourceType("repository")
                .resourceId(repoId.toString())
                .build();

        relationshipWriter.write(relationship);

        log.info("User access granted: repoId={}, targetUserId={}, accessLevel={}",
                repoId, request.userId(), request.accessLevel());
    }

    public List<RepositoryAccessResponse> listAccess(User user, UUID repoId) {
        log.debug("Listing access for repository: repoId={}, userId={}", repoId, user.getId());

        AuthorizationDecision decision = authorizationService.check(
                user.getId().toString(), "view", "repository", repoId.toString());

        if (!decision.isAllowed()) {
            throw new ForbiddenException(
                    "You do not have permission to view this repository.",
                    "view", "repository", repoId.toString(),
                    "You need read, write, or admin access to view this repository.");
        }

        // Read all relationships for this repository
        List<SpiceDBRelationship> relationships = relationshipWriter.readRelationships(
                "repository", repoId.toString(), null);

        // Filter to access relations only
        List<SpiceDBRelationship> accessRelationships = relationships.stream()
                .filter(r -> ACCESS_RELATIONS.contains(r.getRelation()))
                .toList();

        List<RepositoryAccessResponse> accessList = new ArrayList<>();

        // Separate team and user relationships
        List<SpiceDBRelationship> teamRelationships = accessRelationships.stream()
                .filter(r -> "team".equals(r.getSubjectType()))
                .toList();

        List<SpiceDBRelationship> userRelationships = accessRelationships.stream()
                .filter(r -> "user".equals(r.getSubjectType()) && !"*".equals(r.getSubjectId()))
                .toList();

        // Fetch team details
        if (!teamRelationships.isEmpty()) {
            List<UUID> teamIds = teamRelationships.stream()
                    .map(r -> {
                        String subjectId = r.getSubjectId();
                        // Strip #effective_member suffix if present
                        if (subjectId.contains("#")) {
                            subjectId = subjectId.substring(0, subjectId.indexOf("#"));
                        }
                        return UUID.fromString(subjectId);
                    })
                    .distinct()
                    .toList();

            List<Team> teams = teamRepository.findAllById(teamIds);
            Map<UUID, Team> teamMap = teams.stream().collect(Collectors.toMap(Team::getId, t -> t));

            for (SpiceDBRelationship rel : teamRelationships) {
                String subjectId = rel.getSubjectId();
                if (subjectId.contains("#")) {
                    subjectId = subjectId.substring(0, subjectId.indexOf("#"));
                }
                UUID teamId = UUID.fromString(subjectId);
                Team team = teamMap.get(teamId);
                if (team != null) {
                    accessList.add(new RepositoryAccessResponse(
                            RepositoryAccessResponse.AccessType.TEAM,
                            teamId,
                            team.getName(),
                            rel.getRelation()));
                }
            }
        }

        // Fetch user details
        if (!userRelationships.isEmpty()) {
            List<UUID> userIds = userRelationships.stream()
                    .map(r -> UUID.fromString(r.getSubjectId()))
                    .distinct()
                    .toList();

            List<User> users = userRepository.findAllById(userIds);
            Map<UUID, User> userMap = users.stream().collect(Collectors.toMap(User::getId, u -> u));

            for (SpiceDBRelationship rel : userRelationships) {
                UUID userId = UUID.fromString(rel.getSubjectId());
                User member = userMap.get(userId);
                if (member != null) {
                    accessList.add(new RepositoryAccessResponse(
                            RepositoryAccessResponse.AccessType.USER,
                            userId,
                            member.getUsername(),
                            rel.getRelation()));
                }
            }
        }

        return accessList;
    }

    public List<RepositoryTeamCandidateResponse> listGrantableTeams(User user, UUID repoId) {
        log.debug("Listing grantable teams for repository: repoId={}, userId={}", repoId, user.getId());

        AuthorizationDecision decision = authorizationService.check(
                user.getId().toString(), "manage_access", "repository", repoId.toString());

        if (!decision.isAllowed()) {
            throw new ForbiddenException(
                    "You do not have permission to manage access for this repository.",
                    "manage_access", "repository", repoId.toString(),
                    "Only repository admins can grant access to teams.");
        }

        Repository repo = repositoryRepository.findById(repoId)
                .orElseThrow(() -> new NotFoundException(
                        "Repository not found: " + repoId,
                        "repository", repoId.toString()));

        List<Team> teams = teamRepository.findByOrganizationId(repo.getOrganization().getId());

        return teams.stream()
                .sorted(Comparator.comparing(Team::getName, String.CASE_INSENSITIVE_ORDER))
                .map(team -> new RepositoryTeamCandidateResponse(team.getId(), team.getName()))
                .toList();
    }

    public void revokeTeamAccess(User user, UUID repoId, UUID teamId) {
        log.info("Revoking team access: repoId={}, teamId={}, userId={}", repoId, teamId, user.getId());

        AuthorizationDecision decision = authorizationService.check(
                user.getId().toString(), "manage_access", "repository", repoId.toString());

        if (!decision.isAllowed()) {
            throw new ForbiddenException(
                    "You do not have permission to manage access for this repository.",
                    "manage_access", "repository", repoId.toString(),
                    "Only repository admins can revoke access.");
        }

        removeExistingTeamAccess(repoId, teamId);

        log.info("Team access revoked: repoId={}, teamId={}", repoId, teamId);
    }

    public void revokeUserAccess(User user, UUID repoId, UUID userId) {
        log.info("Revoking user access: repoId={}, targetUserId={}, userId={}", repoId, userId, user.getId());

        AuthorizationDecision decision = authorizationService.check(
                user.getId().toString(), "manage_access", "repository", repoId.toString());

        if (!decision.isAllowed()) {
            throw new ForbiddenException(
                    "You do not have permission to manage access for this repository.",
                    "manage_access", "repository", repoId.toString(),
                    "Only repository admins can revoke access.");
        }

        removeExistingUserAccess(repoId, userId);

        log.info("User access revoked: repoId={}, targetUserId={}", repoId, userId);
    }

    private void removeExistingTeamAccess(UUID repoId, UUID teamId) {
        // Read existing relationships and remove any access relations for this team
        List<SpiceDBRelationship> relationships = relationshipWriter.readRelationships(
                "repository", repoId.toString(), "team");

        List<SpiceDBRelationship> teamAccessRels = relationships.stream()
                .filter(r -> ACCESS_RELATIONS.contains(r.getRelation()))
                .filter(r -> {
                    String subjectId = r.getSubjectId();
                    if (subjectId.contains("#")) {
                        subjectId = subjectId.substring(0, subjectId.indexOf("#"));
                    }
                    return subjectId.equals(teamId.toString());
                })
                .toList();

        if (!teamAccessRels.isEmpty()) {
            relationshipWriter.delete(teamAccessRels);
        }
    }

    private void removeExistingUserAccess(UUID repoId, UUID userId) {
        // Read existing relationships and remove any access relations for this user
        List<SpiceDBRelationship> relationships = relationshipWriter.readRelationships(
                "repository", repoId.toString(), "user");

        List<SpiceDBRelationship> userAccessRels = relationships.stream()
                .filter(r -> ACCESS_RELATIONS.contains(r.getRelation()))
                .filter(r -> r.getSubjectId().equals(userId.toString()))
                .toList();

        if (!userAccessRels.isEmpty()) {
            relationshipWriter.delete(userAccessRels);
        }
    }
}
