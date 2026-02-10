package com.gitty.api.service;

import com.gitty.api.dto.repository.CreateRepositoryRequest;
import com.gitty.api.dto.repository.RepositoryResponse;
import com.gitty.api.dto.repository.UpdateRepositoryRequest;
import com.gitty.api.entity.Organization;
import com.gitty.api.entity.Repository;
import com.gitty.api.entity.RepositoryVisibility;
import com.gitty.api.entity.User;
import com.gitty.api.exception.ConflictException;
import com.gitty.api.exception.ForbiddenException;
import com.gitty.api.exception.NotFoundException;
import com.gitty.api.repository.OrganizationRepository;
import com.gitty.api.repository.RepositoryRepository;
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
import java.util.Map;
import java.util.UUID;

@Service
public class RepositoryService {

    private static final Logger log = LoggerFactory.getLogger(RepositoryService.class);

    private final RepositoryRepository repositoryRepository;
    private final OrganizationRepository organizationRepository;
    private final AuthorizationService authorizationService;
    private final RelationshipWriter relationshipWriter;
    private final ConsistencyHelper consistencyHelper;
    private final GitRepositoryService gitRepositoryService;

    public RepositoryService(RepositoryRepository repositoryRepository,
                             OrganizationRepository organizationRepository,
                             AuthorizationService authorizationService,
                             RelationshipWriter relationshipWriter,
                             ConsistencyHelper consistencyHelper,
                             GitRepositoryService gitRepositoryService) {
        this.repositoryRepository = repositoryRepository;
        this.organizationRepository = organizationRepository;
        this.authorizationService = authorizationService;
        this.relationshipWriter = relationshipWriter;
        this.consistencyHelper = consistencyHelper;
        this.gitRepositoryService = gitRepositoryService;
    }

    @Transactional
    public RepositoryResponse createRepository(User creator, UUID orgId, CreateRepositoryRequest request) {
        log.info("Creating repository: name={}, orgId={}, creator={}", request.name(), orgId, creator.getId());

        AuthorizationDecision decision = authorizationService.check(
                creator.getId().toString(), "create_repository", "organization", orgId.toString());

        if (!decision.isAllowed()) {
            throw new ForbiddenException(
                    "You do not have permission to create repositories in this organization.",
                    "create_repository", "organization", orgId.toString(),
                    "Only organization owners and admins can create repositories.");
        }

        Organization org = organizationRepository.findById(orgId)
                .orElseThrow(() -> new NotFoundException(
                        "Organization not found: " + orgId,
                        "organization", orgId.toString()));

        if (repositoryRepository.findByOrganizationIdAndName(orgId, request.name()).isPresent()) {
            throw new ConflictException(
                    "A repository with name '" + request.name() + "' already exists in this organization.",
                    "name");
        }

        UUID repoId = UUID.randomUUID();

        Repository repo = Repository.builder()
                .id(repoId)
                .name(request.name())
                .description(request.description())
                .visibility(request.visibility())
                .organization(org)
                .build();

        Repository savedRepo = consistencyHelper.createWithRelationships(
                () -> {
                    List<SpiceDBRelationship> relationships = new ArrayList<>();

                    // organization -> repository relationship
                    relationships.add(SpiceDBRelationship.builder()
                            .subjectType("organization")
                            .subjectId(orgId.toString())
                            .relation("organization")
                            .resourceType("repository")
                            .resourceId(repoId.toString())
                            .build());

                    // creator becomes admin
                    relationships.add(SpiceDBRelationship.builder()
                            .subjectType("user")
                            .subjectId(creator.getId().toString())
                            .relation("admin")
                            .resourceType("repository")
                            .resourceId(repoId.toString())
                            .build());

                    // public repository: add user:* public_reader
                    if (request.visibility() == RepositoryVisibility.PUBLIC) {
                        relationships.add(SpiceDBRelationship.builder()
                                .subjectType("user")
                                .subjectId("*")
                                .relation("public_reader")
                                .resourceType("repository")
                                .resourceId(repoId.toString())
                                .build());
                    }

                    return relationships;
                },
                () -> repositoryRepository.saveAndFlush(repo)
        );

        gitRepositoryService.initializeRepository(org.getName(), request.name(), request.initializeWithReadme());

        log.info("Repository created: id={}, name={}, orgId={}", savedRepo.getId(), savedRepo.getName(), orgId);
        return RepositoryResponse.fromEntity(savedRepo);
    }

    public RepositoryResponse getRepository(User user, UUID repoId) {
        log.debug("Getting repository: repoId={}, userId={}", repoId, user.getId());

        Repository repo = repositoryRepository.findById(repoId)
                .orElseThrow(() -> new NotFoundException(
                        "Repository not found: " + repoId,
                        "repository", repoId.toString()));

        AuthorizationDecision decision = authorizationService.check(
                user.getId().toString(), "view", "repository", repoId.toString());

        if (!decision.isAllowed()) {
            throw new ForbiddenException(
                    "You do not have permission to view this repository.",
                    "view", "repository", repoId.toString(),
                    "You need read, write, or admin access to view this repository.");
        }

        return RepositoryResponse.fromEntity(repo);
    }

    public List<RepositoryResponse> listOrganizationRepositories(User user, UUID orgId) {
        log.debug("Listing repositories for organization: orgId={}, userId={}", orgId, user.getId());

        AuthorizationDecision decision = authorizationService.check(
                user.getId().toString(), "view", "organization", orgId.toString());

        if (!decision.isAllowed()) {
            throw new ForbiddenException(
                    "You do not have permission to view this organization.",
                    "view", "organization", orgId.toString(),
                    "You need to be a member of this organization to list its repositories.");
        }

        List<Repository> repositories = repositoryRepository.findByOrganizationId(orgId);

        if (repositories.isEmpty()) {
            return List.of();
        }

        // Bulk check view permission on all repositories
        List<String> repoIds = repositories.stream()
                .map(r -> r.getId().toString())
                .toList();

        Map<String, AuthorizationDecision> decisions = authorizationService.checkBulk(
                user.getId().toString(), "view", "repository", repoIds);

        return repositories.stream()
                .filter(r -> {
                    AuthorizationDecision repoDecision = decisions.get(r.getId().toString());
                    return repoDecision != null && repoDecision.isAllowed();
                })
                .map(RepositoryResponse::fromEntity)
                .toList();
    }

    @Transactional
    public RepositoryResponse updateRepository(User user, UUID repoId, UpdateRepositoryRequest request) {
        log.info("Updating repository: repoId={}, userId={}", repoId, user.getId());

        AuthorizationDecision decision = authorizationService.check(
                user.getId().toString(), "manage_access", "repository", repoId.toString());

        if (!decision.isAllowed()) {
            throw new ForbiddenException(
                    "You do not have permission to update this repository.",
                    "manage_access", "repository", repoId.toString(),
                    "You need admin access to manage repository settings.");
        }

        Repository repo = repositoryRepository.findById(repoId)
                .orElseThrow(() -> new NotFoundException(
                        "Repository not found: " + repoId,
                        "repository", repoId.toString()));

        List<SpiceDBRelationship> newRelationships = new ArrayList<>();
        List<SpiceDBRelationship> removedRelationships = new ArrayList<>();

        // Detect visibility change
        if (request.visibility() != null && request.visibility() != repo.getVisibility()) {
            if (request.visibility() == RepositoryVisibility.PUBLIC) {
                // PRIVATE -> PUBLIC: add user:* public_reader
                newRelationships.add(SpiceDBRelationship.builder()
                        .subjectType("user")
                        .subjectId("*")
                        .relation("public_reader")
                        .resourceType("repository")
                        .resourceId(repoId.toString())
                        .build());
            } else {
                // PUBLIC -> PRIVATE: remove user:* public_reader
                removedRelationships.add(SpiceDBRelationship.builder()
                        .subjectType("user")
                        .subjectId("*")
                        .relation("public_reader")
                        .resourceType("repository")
                        .resourceId(repoId.toString())
                        .build());
            }
            repo.setVisibility(request.visibility());
        }

        if (request.description() != null) {
            repo.setDescription(request.description());
        }
        if (request.defaultBranch() != null) {
            repo.setDefaultBranch(request.defaultBranch());
        }

        Repository savedRepo = consistencyHelper.updateWithRelationships(
                () -> repositoryRepository.saveAndFlush(repo),
                newRelationships,
                removedRelationships);

        log.info("Repository updated: id={}", savedRepo.getId());
        return RepositoryResponse.fromEntity(savedRepo);
    }

    @Transactional
    public void deleteRepository(User user, UUID repoId) {
        log.info("Deleting repository: repoId={}, userId={}", repoId, user.getId());

        AuthorizationDecision decision = authorizationService.check(
                user.getId().toString(), "delete", "repository", repoId.toString());

        if (!decision.isAllowed()) {
            throw new ForbiddenException(
                    "You do not have permission to delete this repository.",
                    "delete", "repository", repoId.toString(),
                    "Only repository admins can delete repositories.");
        }

        Repository repo = repositoryRepository.findById(repoId)
                .orElseThrow(() -> new NotFoundException(
                        "Repository not found: " + repoId,
                        "repository", repoId.toString()));

        // Collect all SpiceDB relationships for this repository
        List<SpiceDBRelationship> relationships = relationshipWriter.readRelationships(
                "repository", repoId.toString(), null);

        consistencyHelper.deleteWithRelationships(
                () -> repositoryRepository.delete(repo),
                relationships);

        gitRepositoryService.deleteRepository(repo.getOrganization().getName(), repo.getName());

        log.info("Repository deleted: id={}", repoId);
    }
}
