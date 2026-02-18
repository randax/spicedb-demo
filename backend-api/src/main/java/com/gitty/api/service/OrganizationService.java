package com.gitty.api.service;

import com.gitty.api.dto.organization.*;
import com.gitty.api.entity.Organization;
import com.gitty.api.entity.User;
import com.gitty.api.exception.ConflictException;
import com.gitty.api.exception.ForbiddenException;
import com.gitty.api.exception.NotFoundException;
import com.gitty.api.repository.OrganizationRepository;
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
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;

@Service
public class OrganizationService {

    private static final Logger log = LoggerFactory.getLogger(OrganizationService.class);

    private static final Set<String> ORG_USER_RELATIONS = Set.of("owner", "admin", "member", "billing");

    private final OrganizationRepository organizationRepository;
    private final UserRepository userRepository;
    private final AuthorizationService authorizationService;
    private final RelationshipWriter relationshipWriter;
    private final ConsistencyHelper consistencyHelper;

    public OrganizationService(OrganizationRepository organizationRepository,
                               UserRepository userRepository,
                               AuthorizationService authorizationService,
                               RelationshipWriter relationshipWriter,
                               ConsistencyHelper consistencyHelper) {
        this.organizationRepository = organizationRepository;
        this.userRepository = userRepository;
        this.authorizationService = authorizationService;
        this.relationshipWriter = relationshipWriter;
        this.consistencyHelper = consistencyHelper;
    }

    @Transactional
    public OrganizationResponse createOrganization(User creator, CreateOrganizationRequest request) {
        log.info("Creating organization: name={}, creator={}", request.name(), creator.getId());

        if (organizationRepository.findByName(request.name()).isPresent()) {
            throw new ConflictException(
                    "An organization with name '" + request.name() + "' already exists.",
                    "name");
        }

        Organization org = Organization.builder()
                .id(UUID.randomUUID())
                .name(request.name())
                .displayName(request.displayName())
                .description(request.description())
                .build();

        Organization savedOrg = consistencyHelper.createWithRelationships(
                () -> List.of(SpiceDBRelationship.builder()
                        .subjectType("user")
                        .subjectId(creator.getId().toString())
                        .relation("owner")
                        .resourceType("organization")
                        .resourceId(org.getId().toString())
                        .build()),
                () -> organizationRepository.saveAndFlush(org)
        );

        log.info("Organization created: id={}, name={}", savedOrg.getId(), savedOrg.getName());
        return OrganizationResponse.fromEntity(savedOrg);
    }

    public OrganizationResponse getOrganization(User user, UUID orgId) {
        log.debug("Getting organization: orgId={}, userId={}", orgId, user.getId());

        Organization org = organizationRepository.findById(orgId)
                .orElseThrow(() -> new NotFoundException(
                        "Organization not found: " + orgId,
                        "organization", orgId.toString()));

        AuthorizationDecision decision = authorizationService.check(
                user.getId().toString(), "view", "organization", orgId.toString());

        if (!decision.isAllowed()) {
            throw new ForbiddenException(
                    "You do not have permission to view this organization.",
                    "view", "organization", orgId.toString(),
                    "You need to be a member, admin, or owner of this organization.");
        }

        return OrganizationResponse.fromEntity(org);
    }

    public List<OrganizationResponse> listUserOrganizations(User user) {
        log.debug("Listing organizations for user: userId={}", user.getId());

        List<String> orgIds = authorizationService.listAuthorized(
                user.getId().toString(), "view", "organization");

        if (orgIds.isEmpty()) {
            return List.of();
        }

        List<UUID> uuids = orgIds.stream()
                .map(this::tryParseUuid)
                .flatMap(Optional::stream)
                .distinct()
                .toList();

        if (uuids.isEmpty()) {
            return List.of();
        }

        if (uuids.size() != orgIds.size()) {
            log.warn("Ignoring {} non-UUID organization IDs returned from SpiceDB for user {}: {}",
                    orgIds.size() - uuids.size(), user.getId(), orgIds);
        }

        return organizationRepository.findAllById(uuids).stream()
                .map(OrganizationResponse::fromEntity)
                .toList();
    }

    @Transactional
    public OrganizationResponse updateOrganization(User user, UUID orgId, UpdateOrganizationRequest request) {
        log.info("Updating organization: orgId={}, userId={}", orgId, user.getId());

        AuthorizationDecision decision = authorizationService.check(
                user.getId().toString(), "create_team", "organization", orgId.toString());

        if (!decision.isAllowed()) {
            throw new ForbiddenException(
                    "You do not have permission to update this organization.",
                    "create_team", "organization", orgId.toString(),
                    "Only organization owners and admins can update organization details.");
        }

        Organization org = organizationRepository.findById(orgId)
                .orElseThrow(() -> new NotFoundException(
                        "Organization not found: " + orgId,
                        "organization", orgId.toString()));

        if (request.displayName() != null) {
            org.setDisplayName(request.displayName());
        }
        if (request.description() != null) {
            org.setDescription(request.description());
        }

        Organization saved = organizationRepository.save(org);
        log.info("Organization updated: id={}", saved.getId());
        return OrganizationResponse.fromEntity(saved);
    }

    @Transactional
    public void deleteOrganization(User user, UUID orgId) {
        log.info("Deleting organization: orgId={}, userId={}", orgId, user.getId());

        AuthorizationDecision decision = authorizationService.check(
                user.getId().toString(), "create_team", "organization", orgId.toString());

        if (!decision.isAllowed()) {
            throw new ForbiddenException(
                    "You do not have permission to delete this organization.",
                    "create_team", "organization", orgId.toString(),
                    "Only organization owners and admins can delete the organization.");
        }

        Organization org = organizationRepository.findById(orgId)
                .orElseThrow(() -> new NotFoundException(
                        "Organization not found: " + orgId,
                        "organization", orgId.toString()));

        // Collect all SpiceDB relationships to delete
        List<SpiceDBRelationship> relationships = relationshipWriter.readRelationships(
                "organization", orgId.toString(), "user");

        List<SpiceDBRelationship> allRelationshipsToDelete = new ArrayList<>(relationships);

        for (var team : org.getTeams()) {
            List<SpiceDBRelationship> teamRels = relationshipWriter.readRelationships(
                    "team", team.getId().toString(), null);
            allRelationshipsToDelete.addAll(teamRels);
        }

        consistencyHelper.deleteWithRelationships(
                () -> organizationRepository.delete(org),
                allRelationshipsToDelete);

        log.info("Organization deleted: id={}", orgId);
    }

    @Transactional
    public List<OrganizationMemberResponse> inviteMembers(User user, UUID orgId, InviteMemberRequest request) {
        log.info("Inviting members to organization: orgId={}, userId={}, memberCount={}",
                orgId, user.getId(), request.userIds().size());

        AuthorizationDecision decision = authorizationService.check(
                user.getId().toString(), "invite_member", "organization", orgId.toString());

        if (!decision.isAllowed()) {
            throw new ForbiddenException(
                    "You do not have permission to invite members to this organization.",
                    "invite_member", "organization", orgId.toString(),
                    "Only organization owners and admins can invite members.");
        }

        // Verify organization exists
        organizationRepository.findById(orgId)
                .orElseThrow(() -> new NotFoundException(
                        "Organization not found: " + orgId,
                        "organization", orgId.toString()));

        // Validate all users exist
        List<User> users = userRepository.findAllById(request.userIds());
        if (users.size() != request.userIds().size()) {
            Set<UUID> foundIds = users.stream().map(User::getId).collect(Collectors.toSet());
            List<UUID> missingIds = request.userIds().stream()
                    .filter(id -> !foundIds.contains(id))
                    .toList();
            throw new NotFoundException("Users not found: " + missingIds);
        }

        // Create SpiceDB relationships
        String relation = request.role().toRelation();
        List<SpiceDBRelationship> relationships = users.stream()
                .map(u -> SpiceDBRelationship.builder()
                        .subjectType("user")
                        .subjectId(u.getId().toString())
                        .relation(relation)
                        .resourceType("organization")
                        .resourceId(orgId.toString())
                        .build())
                .toList();

        relationshipWriter.write(relationships);

        log.info("Members invited to organization: orgId={}, role={}, count={}",
                orgId, request.role(), users.size());

        return users.stream()
                .map(u -> new OrganizationMemberResponse(
                        u.getId(), u.getUsername(), u.getEmail(),
                        u.getDisplayName(), request.role(), null))
                .toList();
    }

    public List<OrganizationMemberResponse> listMembers(User user, UUID orgId) {
        log.debug("Listing members of organization: orgId={}, userId={}", orgId, user.getId());

        AuthorizationDecision decision = authorizationService.check(
                user.getId().toString(), "view", "organization", orgId.toString());

        if (!decision.isAllowed()) {
            throw new ForbiddenException(
                    "You do not have permission to view this organization's members.",
                    "view", "organization", orgId.toString(),
                    "You need to be a member, admin, or owner of this organization.");
        }

        // Query SpiceDB for all user relationships on this organization
        List<SpiceDBRelationship> relationships = relationshipWriter.readRelationships(
                "organization", orgId.toString(), "user");

        // Filter to only org role relations
        List<SpiceDBRelationship> memberRelationships = relationships.stream()
                .filter(r -> ORG_USER_RELATIONS.contains(r.getRelation()))
                .toList();

        if (memberRelationships.isEmpty()) {
            return List.of();
        }

        // Fetch user details from PostgreSQL
        List<UUID> userIds = memberRelationships.stream()
                .map(r -> UUID.fromString(r.getSubjectId()))
                .distinct()
                .toList();

        List<User> users = userRepository.findAllById(userIds);
        var userMap = users.stream().collect(Collectors.toMap(User::getId, u -> u));

        return memberRelationships.stream()
                .map(r -> {
                    UUID userId = UUID.fromString(r.getSubjectId());
                    User member = userMap.get(userId);
                    if (member == null) return null;
                    return new OrganizationMemberResponse(
                            member.getId(), member.getUsername(), member.getEmail(),
                            member.getDisplayName(),
                            OrganizationRole.fromRelation(r.getRelation()),
                            null);
                })
                .filter(r -> r != null)
                .toList();
    }

    @Transactional
    public OrganizationMemberResponse updateMemberRole(User user, UUID orgId, UUID memberId, UpdateMemberRoleRequest request) {
        log.info("Updating member role: orgId={}, memberId={}, newRole={}", orgId, memberId, request.role());

        AuthorizationDecision decision = authorizationService.check(
                user.getId().toString(), "invite_member", "organization", orgId.toString());

        if (!decision.isAllowed()) {
            throw new ForbiddenException(
                    "You do not have permission to update member roles in this organization.",
                    "invite_member", "organization", orgId.toString(),
                    "Only organization owners and admins can change member roles.");
        }

        // Find the member's current role by reading their relationships
        List<SpiceDBRelationship> memberRelationships = relationshipWriter.readRelationships(
                "organization", orgId.toString(), "user");

        List<SpiceDBRelationship> currentRoles = memberRelationships.stream()
                .filter(r -> r.getSubjectId().equals(memberId.toString()) && ORG_USER_RELATIONS.contains(r.getRelation()))
                .toList();

        if (currentRoles.isEmpty()) {
            throw new NotFoundException(
                    "User " + memberId + " is not a member of organization " + orgId,
                    "organization_member", memberId.toString());
        }

        // Delete old relationships and create new one
        SpiceDBRelationship newRelationship = SpiceDBRelationship.builder()
                .subjectType("user")
                .subjectId(memberId.toString())
                .relation(request.role().toRelation())
                .resourceType("organization")
                .resourceId(orgId.toString())
                .build();

        consistencyHelper.updateWithRelationships(
                () -> null,
                List.of(newRelationship),
                currentRoles);

        User member = userRepository.findById(memberId)
                .orElseThrow(() -> new NotFoundException("User not found: " + memberId));

        log.info("Member role updated: orgId={}, memberId={}, newRole={}", orgId, memberId, request.role());

        return new OrganizationMemberResponse(
                member.getId(), member.getUsername(), member.getEmail(),
                member.getDisplayName(), request.role(), null);
    }

    public void removeMember(User user, UUID orgId, UUID memberId) {
        log.info("Removing member from organization: orgId={}, memberId={}", orgId, memberId);

        AuthorizationDecision decision = authorizationService.check(
                user.getId().toString(), "invite_member", "organization", orgId.toString());

        if (!decision.isAllowed()) {
            throw new ForbiddenException(
                    "You do not have permission to remove members from this organization.",
                    "invite_member", "organization", orgId.toString(),
                    "Only organization owners and admins can remove members.");
        }

        // Find the member's current relationships
        List<SpiceDBRelationship> memberRelationships = relationshipWriter.readRelationships(
                "organization", orgId.toString(), "user");

        List<SpiceDBRelationship> memberRoles = memberRelationships.stream()
                .filter(r -> r.getSubjectId().equals(memberId.toString()) && ORG_USER_RELATIONS.contains(r.getRelation()))
                .toList();

        if (memberRoles.isEmpty()) {
            throw new NotFoundException(
                    "User " + memberId + " is not a member of organization " + orgId,
                    "organization_member", memberId.toString());
        }

        relationshipWriter.delete(memberRoles);

        log.info("Member removed from organization: orgId={}, memberId={}", orgId, memberId);
    }

    private Optional<UUID> tryParseUuid(String value) {
        try {
            return Optional.of(UUID.fromString(value));
        } catch (IllegalArgumentException ex) {
            return Optional.empty();
        }
    }
}
