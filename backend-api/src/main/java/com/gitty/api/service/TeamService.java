package com.gitty.api.service;

import com.gitty.api.dto.team.*;
import com.gitty.api.entity.Organization;
import com.gitty.api.entity.Team;
import com.gitty.api.entity.TeamPrivacy;
import com.gitty.api.entity.User;
import com.gitty.api.exception.ConflictException;
import com.gitty.api.exception.ForbiddenException;
import com.gitty.api.exception.NotFoundException;
import com.gitty.api.repository.OrganizationRepository;
import com.gitty.api.repository.TeamRepository;
import com.gitty.api.repository.UserRepository;
import com.gitty.api.spicedb.model.AuthorizationDecision;
import com.gitty.api.spicedb.model.SpiceDBRelationship;
import com.gitty.api.spicedb.service.AuthorizationService;
import com.gitty.api.spicedb.service.ConsistencyHelper;
import com.gitty.api.spicedb.service.RelationshipWriter;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;

@Service
public class TeamService {

    private static final Logger log = LoggerFactory.getLogger(TeamService.class);

    private final TeamRepository teamRepository;
    private final OrganizationRepository organizationRepository;
    private final UserRepository userRepository;
    private final AuthorizationService authorizationService;
    private final RelationshipWriter relationshipWriter;
    private final ConsistencyHelper consistencyHelper;

    public TeamService(TeamRepository teamRepository,
                       OrganizationRepository organizationRepository,
                       UserRepository userRepository,
                       AuthorizationService authorizationService,
                       RelationshipWriter relationshipWriter,
                       ConsistencyHelper consistencyHelper) {
        this.teamRepository = teamRepository;
        this.organizationRepository = organizationRepository;
        this.userRepository = userRepository;
        this.authorizationService = authorizationService;
        this.relationshipWriter = relationshipWriter;
        this.consistencyHelper = consistencyHelper;
    }

    @Transactional
    public TeamResponse createTeam(User creator, UUID orgId, CreateTeamRequest request) {
        log.info("Creating team: name={}, orgId={}, creator={}", request.name(), orgId, creator.getId());

        AuthorizationDecision decision = authorizationService.check(
                creator.getId().toString(), "create_team", "organization", orgId.toString());

        if (!decision.isAllowed()) {
            throw new ForbiddenException(
                    "You do not have permission to create teams in this organization.",
                    "create_team", "organization", orgId.toString(),
                    "Only organization owners and admins can create teams.");
        }

        Organization org = organizationRepository.findById(orgId)
                .orElseThrow(() -> new NotFoundException(
                        "Organization not found: " + orgId,
                        "organization", orgId.toString()));

        // Validate team name uniqueness within organization
        if (teamRepository.findByOrganizationIdAndName(orgId, request.name()).isPresent()) {
            throw new ConflictException(
                    "A team with name '" + request.name() + "' already exists in this organization.",
                    "name");
        }

        // Validate parent team if provided
        Team parentTeam = null;
        if (request.parentTeamId() != null) {
            parentTeam = teamRepository.findById(request.parentTeamId())
                    .orElseThrow(() -> new NotFoundException(
                            "Parent team not found: " + request.parentTeamId(),
                            "team", request.parentTeamId().toString()));

            if (!parentTeam.getOrganization().getId().equals(orgId)) {
                throw new ConflictException(
                        "Parent team does not belong to this organization.",
                        "parentTeamId");
            }
        }

        UUID teamId = UUID.randomUUID();
        Team finalParentTeam = parentTeam;

        Team team = Team.builder()
                .id(teamId)
                .name(request.name())
                .description(request.description())
                .privacy(request.privacy() != null ? request.privacy() : TeamPrivacy.visible)
                .organization(org)
                .parentTeam(parentTeam)
                .build();

        Team savedTeam = consistencyHelper.createWithRelationships(
                () -> {
                    List<SpiceDBRelationship> relationships = new ArrayList<>();

                    // team -> organization relationship
                    relationships.add(SpiceDBRelationship.builder()
                            .subjectType("organization")
                            .subjectId(orgId.toString())
                            .relation("organization")
                            .resourceType("team")
                            .resourceId(teamId.toString())
                            .build());

                    // creator becomes member
                    relationships.add(SpiceDBRelationship.builder()
                            .subjectType("user")
                            .subjectId(creator.getId().toString())
                            .relation("member")
                            .resourceType("team")
                            .resourceId(teamId.toString())
                            .build());

                    // parent team -> child relationship
                    // The parent has a "child" relation pointing to this new team
                    if (finalParentTeam != null) {
                        relationships.add(SpiceDBRelationship.builder()
                                .subjectType("team")
                                .subjectId(teamId.toString())
                                .relation("child")
                                .resourceType("team")
                                .resourceId(finalParentTeam.getId().toString())
                                .build());
                    }

                    return relationships;
                },
                () -> teamRepository.saveAndFlush(team)
        );

        log.info("Team created: id={}, name={}, orgId={}", savedTeam.getId(), savedTeam.getName(), orgId);
        return TeamResponse.fromEntity(savedTeam);
    }

    public TeamResponse getTeam(User user, UUID teamId) {
        log.debug("Getting team: teamId={}, userId={}", teamId, user.getId());

        Team team = teamRepository.findById(teamId)
                .orElseThrow(() -> new NotFoundException(
                        "Team not found: " + teamId,
                        "team", teamId.toString()));

        AuthorizationDecision decision = authorizationService.check(
                user.getId().toString(), "view", "team", teamId.toString());

        if (!decision.isAllowed()) {
            throw new ForbiddenException(
                    "You do not have permission to view this team.",
                    "view", "team", teamId.toString(),
                    "You need to be a team member or organization member to view this team.");
        }

        return TeamResponse.fromEntity(team);
    }

    public List<TeamResponse> listOrganizationTeams(User user, UUID orgId) {
        log.debug("Listing teams for organization: orgId={}, userId={}", orgId, user.getId());

        AuthorizationDecision decision = authorizationService.check(
                user.getId().toString(), "view", "organization", orgId.toString());

        if (!decision.isAllowed()) {
            throw new ForbiddenException(
                    "You do not have permission to view this organization's teams.",
                    "view", "organization", orgId.toString(),
                    "You need to be a member of this organization to list its teams.");
        }

        List<Team> teams = teamRepository.findByOrganizationId(orgId);

        // Filter secret teams: only show if user is a team member
        return teams.stream()
                .filter(team -> {
                    if (team.getPrivacy() != TeamPrivacy.secret) {
                        return true;
                    }
                    AuthorizationDecision teamView = authorizationService.check(
                            user.getId().toString(), "view", "team", team.getId().toString());
                    return teamView.isAllowed();
                })
                .map(TeamResponse::fromEntity)
                .toList();
    }

    @Transactional
    public TeamResponse updateTeam(User user, UUID teamId, UpdateTeamRequest request) {
        log.info("Updating team: teamId={}, userId={}", teamId, user.getId());

        AuthorizationDecision decision = authorizationService.check(
                user.getId().toString(), "manage", "team", teamId.toString());

        if (!decision.isAllowed()) {
            throw new ForbiddenException(
                    "You do not have permission to manage this team.",
                    "manage", "team", teamId.toString(),
                    "Only organization owners and admins can manage teams.");
        }

        Team team = teamRepository.findById(teamId)
                .orElseThrow(() -> new NotFoundException(
                        "Team not found: " + teamId,
                        "team", teamId.toString()));

        List<SpiceDBRelationship> newRelationships = new ArrayList<>();
        List<SpiceDBRelationship> removedRelationships = new ArrayList<>();

        // Detect parent team change
        if (request.parentTeamId() != null) {
            UUID oldParentId = team.getParentTeam() != null ? team.getParentTeam().getId() : null;

            if (!request.parentTeamId().equals(oldParentId)) {
                // Remove old child relationship
                if (oldParentId != null) {
                    removedRelationships.add(SpiceDBRelationship.builder()
                            .subjectType("team")
                            .subjectId(teamId.toString())
                            .relation("child")
                            .resourceType("team")
                            .resourceId(oldParentId.toString())
                            .build());
                }

                // Add new child relationship
                Team newParent = teamRepository.findById(request.parentTeamId())
                        .orElseThrow(() -> new NotFoundException(
                                "Parent team not found: " + request.parentTeamId(),
                                "team", request.parentTeamId().toString()));

                if (!newParent.getOrganization().getId().equals(team.getOrganization().getId())) {
                    throw new ConflictException(
                            "Parent team does not belong to the same organization.",
                            "parentTeamId");
                }

                newRelationships.add(SpiceDBRelationship.builder()
                        .subjectType("team")
                        .subjectId(teamId.toString())
                        .relation("child")
                        .resourceType("team")
                        .resourceId(request.parentTeamId().toString())
                        .build());

                team.setParentTeam(newParent);
            }
        } else if (team.getParentTeam() != null) {
            // Detach from parent: remove the child SpiceDB edge and clear the Postgres reference
            UUID oldParentId = team.getParentTeam().getId();
            removedRelationships.add(SpiceDBRelationship.builder()
                    .subjectType("team")
                    .subjectId(teamId.toString())
                    .relation("child")
                    .resourceType("team")
                    .resourceId(oldParentId.toString())
                    .build());
            team.setParentTeam(null);
        }

        if (request.name() != null) {
            // Check uniqueness
            teamRepository.findByOrganizationIdAndName(team.getOrganization().getId(), request.name())
                    .filter(existing -> !existing.getId().equals(teamId))
                    .ifPresent(existing -> {
                        throw new ConflictException(
                                "A team with name '" + request.name() + "' already exists in this organization.",
                                "name");
                    });
            team.setName(request.name());
        }
        if (request.description() != null) {
            team.setDescription(request.description());
        }
        if (request.privacy() != null) {
            team.setPrivacy(request.privacy());
        }

        Team savedTeam = consistencyHelper.updateWithRelationships(
                () -> teamRepository.saveAndFlush(team),
                newRelationships,
                removedRelationships);

        log.info("Team updated: id={}", savedTeam.getId());
        return TeamResponse.fromEntity(savedTeam);
    }

    @Transactional
    public void deleteTeam(User user, UUID teamId) {
        log.info("Deleting team: teamId={}, userId={}", teamId, user.getId());

        AuthorizationDecision decision = authorizationService.check(
                user.getId().toString(), "manage", "team", teamId.toString());

        if (!decision.isAllowed()) {
            throw new ForbiddenException(
                    "You do not have permission to delete this team.",
                    "manage", "team", teamId.toString(),
                    "Only organization owners and admins can delete teams.");
        }

        Team team = teamRepository.findById(teamId)
                .orElseThrow(() -> new NotFoundException(
                        "Team not found: " + teamId,
                        "team", teamId.toString()));

        // Collect all SpiceDB relationships for this team
        List<SpiceDBRelationship> relationships = relationshipWriter.readRelationships(
                "team", teamId.toString(), null);

        // Also collect the parent's child relationship pointing to this team
        List<SpiceDBRelationship> allRelationshipsToDelete = new ArrayList<>(relationships);
        if (team.getParentTeam() != null) {
            // The parent team has a "child" relation pointing to this team
            // This should already be included if we read from the parent, but since
            // we read from this team's perspective, we need to add the inverse
            allRelationshipsToDelete.add(SpiceDBRelationship.builder()
                    .subjectType("team")
                    .subjectId(teamId.toString())
                    .relation("child")
                    .resourceType("team")
                    .resourceId(team.getParentTeam().getId().toString())
                    .build());
        }

        // Also delete relationships for child teams recursively
        collectChildTeamRelationships(team, allRelationshipsToDelete);

        consistencyHelper.deleteWithRelationships(
                () -> teamRepository.delete(team),
                allRelationshipsToDelete);

        log.info("Team deleted: id={}", teamId);
    }

    private void collectChildTeamRelationships(Team team, List<SpiceDBRelationship> relationships) {
        List<Team> childTeams = teamRepository.findByParentTeamId(team.getId());
        for (Team child : childTeams) {
            List<SpiceDBRelationship> childRels = relationshipWriter.readRelationships(
                    "team", child.getId().toString(), null);
            relationships.addAll(childRels);
            collectChildTeamRelationships(child, relationships);
        }
    }

    @Transactional
    public List<TeamMemberResponse> addMembers(User user, UUID teamId, AddTeamMembersRequest request) {
        log.info("Adding members to team: teamId={}, userId={}, memberCount={}",
                teamId, user.getId(), request.userIds().size());

        AuthorizationDecision decision = authorizationService.check(
                user.getId().toString(), "add_member", "team", teamId.toString());

        if (!decision.isAllowed()) {
            throw new ForbiddenException(
                    "You do not have permission to add members to this team.",
                    "add_member", "team", teamId.toString(),
                    "Only organization owners and admins can add team members.");
        }

        // Verify team exists
        Team team = teamRepository.findById(teamId)
                .orElseThrow(() -> new NotFoundException(
                        "Team not found: " + teamId,
                        "team", teamId.toString()));

        // Validate all users exist
        List<User> users = userRepository.findAllById(request.userIds());
        if (users.size() != request.userIds().size()) {
            Set<UUID> foundIds = users.stream().map(User::getId).collect(Collectors.toSet());
            List<UUID> missingIds = request.userIds().stream()
                    .filter(id -> !foundIds.contains(id))
                    .toList();
            throw new NotFoundException("Users not found: " + missingIds);
        }

        // Validate users are organization members
        UUID orgId = team.getOrganization().getId();
        for (User member : users) {
            AuthorizationDecision orgCheck = authorizationService.check(
                    member.getId().toString(), "view", "organization", orgId.toString());
            if (!orgCheck.isAllowed()) {
                throw new ForbiddenException(
                        "User " + member.getUsername() + " is not a member of the organization.",
                        "view", "organization", orgId.toString(),
                        "Users must be organization members before being added to a team.");
            }
        }

        // Create SpiceDB relationships
        List<SpiceDBRelationship> relationships = users.stream()
                .map(u -> SpiceDBRelationship.builder()
                        .subjectType("user")
                        .subjectId(u.getId().toString())
                        .relation("member")
                        .resourceType("team")
                        .resourceId(teamId.toString())
                        .build())
                .toList();

        relationshipWriter.write(relationships);

        log.info("Members added to team: teamId={}, count={}", teamId, users.size());

        return users.stream()
                .map(u -> new TeamMemberResponse(
                        u.getId(), u.getUsername(), u.getEmail(),
                        u.getDisplayName(), null))
                .toList();
    }

    public List<TeamMemberResponse> listMembers(User user, UUID teamId) {
        log.debug("Listing members of team: teamId={}, userId={}", teamId, user.getId());

        AuthorizationDecision decision = authorizationService.check(
                user.getId().toString(), "view", "team", teamId.toString());

        if (!decision.isAllowed()) {
            throw new ForbiddenException(
                    "You do not have permission to view this team's members.",
                    "view", "team", teamId.toString(),
                    "You need to be a team member or organization member to view team members.");
        }

        // Query SpiceDB for effective members (includes inherited members from child teams)
        List<String> effectiveMemberIds = authorizationService.lookupSubjects(
                "user", "effective_member", "team", teamId.toString());

        if (effectiveMemberIds.isEmpty()) {
            return List.of();
        }

        List<UUID> userIds = effectiveMemberIds.stream()
                .map(UUID::fromString)
                .distinct()
                .toList();

        List<User> users = userRepository.findAllById(userIds);

        return users.stream()
                .map(member -> new TeamMemberResponse(
                        member.getId(), member.getUsername(), member.getEmail(),
                        member.getDisplayName(), null))
                .toList();
    }

    public void removeMember(User user, UUID teamId, UUID memberId) {
        log.info("Removing member from team: teamId={}, memberId={}", teamId, memberId);

        AuthorizationDecision decision = authorizationService.check(
                user.getId().toString(), "add_member", "team", teamId.toString());

        if (!decision.isAllowed()) {
            throw new ForbiddenException(
                    "You do not have permission to remove members from this team.",
                    "add_member", "team", teamId.toString(),
                    "Only organization owners and admins can remove team members.");
        }

        SpiceDBRelationship relationship = SpiceDBRelationship.builder()
                .subjectType("user")
                .subjectId(memberId.toString())
                .relation("member")
                .resourceType("team")
                .resourceId(teamId.toString())
                .build();

        relationshipWriter.delete(relationship);

        log.info("Member removed from team: teamId={}, memberId={}", teamId, memberId);
    }
}
