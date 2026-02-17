package com.gitty.api.controller;

import com.gitty.api.dto.repository.*;
import com.gitty.api.entity.User;
import com.gitty.api.exception.ForbiddenException;
import com.gitty.api.security.SecurityContextHelper;
import com.gitty.api.service.GitRepositoryService;
import com.gitty.api.service.RepositoryService;
import com.gitty.api.spicedb.model.AuthorizationDecision;
import com.gitty.api.spicedb.service.AuthorizationService;
import jakarta.validation.Valid;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import jakarta.servlet.http.HttpServletRequest;

import java.util.List;
import java.util.Map;
import java.util.UUID;

@RestController
@RequestMapping("/api")
public class RepositoryController {

    private static final Logger log = LoggerFactory.getLogger(RepositoryController.class);

    private final RepositoryService repositoryService;
    private final GitRepositoryService gitRepositoryService;
    private final AuthorizationService authorizationService;

    public RepositoryController(RepositoryService repositoryService,
                                GitRepositoryService gitRepositoryService,
                                AuthorizationService authorizationService) {
        this.repositoryService = repositoryService;
        this.gitRepositoryService = gitRepositoryService;
        this.authorizationService = authorizationService;
    }

    @PostMapping("/organizations/{orgId}/repositories")
    public ResponseEntity<RepositoryResponse> createRepository(
            @PathVariable UUID orgId,
            @Valid @RequestBody CreateRepositoryRequest request) {
        User user = SecurityContextHelper.getCurrentUser();
        log.info("POST /api/organizations/{}/repositories - user={}, name={}", orgId, user.getId(), request.name());

        RepositoryResponse response = repositoryService.createRepository(user, orgId, request);
        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }

    @GetMapping("/repositories/{repoId}")
    public ResponseEntity<RepositoryResponse> getRepository(@PathVariable UUID repoId) {
        User user = SecurityContextHelper.getCurrentUser();
        log.debug("GET /api/repositories/{} - user={}", repoId, user.getId());

        RepositoryResponse response = repositoryService.getRepository(user, repoId);
        return ResponseEntity.ok(response);
    }

    @GetMapping("/organizations/{orgId}/repositories")
    public ResponseEntity<List<RepositoryResponse>> listOrganizationRepositories(@PathVariable UUID orgId) {
        User user = SecurityContextHelper.getCurrentUser();
        log.debug("GET /api/organizations/{}/repositories - user={}", orgId, user.getId());

        List<RepositoryResponse> response = repositoryService.listOrganizationRepositories(user, orgId);
        return ResponseEntity.ok(response);
    }

    @PatchMapping("/repositories/{repoId}")
    public ResponseEntity<RepositoryResponse> updateRepository(
            @PathVariable UUID repoId,
            @Valid @RequestBody UpdateRepositoryRequest request) {
        User user = SecurityContextHelper.getCurrentUser();
        log.info("PATCH /api/repositories/{} - user={}", repoId, user.getId());

        RepositoryResponse response = repositoryService.updateRepository(user, repoId, request);
        return ResponseEntity.ok(response);
    }

    @DeleteMapping("/repositories/{repoId}")
    public ResponseEntity<Void> deleteRepository(@PathVariable UUID repoId) {
        User user = SecurityContextHelper.getCurrentUser();
        log.info("DELETE /api/repositories/{} - user={}", repoId, user.getId());

        repositoryService.deleteRepository(user, repoId);
        return ResponseEntity.noContent().build();
    }

    @GetMapping("/repositories/{repoId}/files")
    public ResponseEntity<List<FileTreeNode>> listFiles(
            @PathVariable UUID repoId,
            @RequestParam(defaultValue = "main") String ref,
            @RequestParam(defaultValue = "/") String path) {
        User user = SecurityContextHelper.getCurrentUser();
        log.debug("GET /api/repositories/{}/files - user={}, ref={}, path={}", repoId, user.getId(), ref, path);

        RepositoryResponse repo = repositoryService.getRepository(user, repoId);
        List<FileTreeNode> files = gitRepositoryService.listFiles(
                repo.organizationName(), repo.name(), ref, path);
        return ResponseEntity.ok(files);
    }

    @GetMapping("/repositories/{repoId}/files/**")
    public ResponseEntity<FileContentResponse> getFileContent(
            @PathVariable UUID repoId,
            @RequestParam(defaultValue = "main") String ref,
            HttpServletRequest request) {
        String prefix = "/api/repositories/" + repoId + "/files/";
        String filePath = request.getRequestURI().substring(prefix.length());
        User user = SecurityContextHelper.getCurrentUser();
        log.debug("GET /api/repositories/{}/files/{} - user={}, ref={}", repoId, filePath, user.getId(), ref);

        RepositoryResponse repo = repositoryService.getRepository(user, repoId);
        FileContentResponse content = gitRepositoryService.getFileContent(
                repo.organizationName(), repo.name(), ref, filePath);
        return ResponseEntity.ok(content);
    }

    @GetMapping("/repositories/{repoId}/commits")
    public ResponseEntity<List<CommitResponse>> listCommits(
            @PathVariable UUID repoId,
            @RequestParam(defaultValue = "main") String ref,
            @RequestParam(defaultValue = "50") int limit) {
        User user = SecurityContextHelper.getCurrentUser();
        log.debug("GET /api/repositories/{}/commits - user={}, ref={}, limit={}", repoId, user.getId(), ref, limit);

        RepositoryResponse repo = repositoryService.getRepository(user, repoId);
        List<CommitResponse> commits = gitRepositoryService.listCommits(
                repo.organizationName(), repo.name(), ref, limit);
        return ResponseEntity.ok(commits);
    }

    @GetMapping("/repositories/{repoId}/commits/{sha}")
    public ResponseEntity<CommitResponse> getCommit(
            @PathVariable UUID repoId,
            @PathVariable String sha) {
        User user = SecurityContextHelper.getCurrentUser();
        log.debug("GET /api/repositories/{}/commits/{} - user={}", repoId, sha, user.getId());

        RepositoryResponse repo = repositoryService.getRepository(user, repoId);
        CommitResponse commit = gitRepositoryService.getCommit(
                repo.organizationName(), repo.name(), sha);
        return ResponseEntity.ok(commit);
    }

    @GetMapping("/repositories/{repoId}/branches")
    public ResponseEntity<List<BranchResponse>> listBranches(@PathVariable UUID repoId) {
        User user = SecurityContextHelper.getCurrentUser();
        log.debug("GET /api/repositories/{}/branches - user={}", repoId, user.getId());

        RepositoryResponse repo = repositoryService.getRepository(user, repoId);
        List<BranchResponse> branches = gitRepositoryService.listBranches(
                repo.organizationName(), repo.name(), repo.defaultBranch());
        return ResponseEntity.ok(branches);
    }

    @PostMapping("/repositories/{repoId}/branches")
    public ResponseEntity<BranchResponse> createBranch(
            @PathVariable UUID repoId,
            @RequestBody Map<String, String> request) {
        User user = SecurityContextHelper.getCurrentUser();
        String branchName = request.get("name");
        String fromRef = request.getOrDefault("fromRef", "main");
        log.info("POST /api/repositories/{}/branches - user={}, name={}, fromRef={}", repoId, user.getId(), branchName, fromRef);

        AuthorizationDecision decision = authorizationService.check(
                user.getId().toString(), "push", "repository", repoId.toString());
        if (!decision.isAllowed()) {
            throw new ForbiddenException(
                    "You do not have permission to push to this repository.",
                    "push", "repository", repoId.toString(),
                    "You need write or admin access to create branches.");
        }

        RepositoryResponse repo = repositoryService.getRepository(user, repoId);
        BranchResponse branch = gitRepositoryService.createBranch(
                repo.organizationName(), repo.name(), branchName, fromRef);
        return ResponseEntity.status(HttpStatus.CREATED).body(branch);
    }

    @DeleteMapping("/repositories/{repoId}/branches/{name}")
    public ResponseEntity<Void> deleteBranch(
            @PathVariable UUID repoId,
            @PathVariable String name) {
        User user = SecurityContextHelper.getCurrentUser();
        log.info("DELETE /api/repositories/{}/branches/{} - user={}", repoId, name, user.getId());

        AuthorizationDecision decision = authorizationService.check(
                user.getId().toString(), "delete", "repository", repoId.toString());
        if (!decision.isAllowed()) {
            throw new ForbiddenException(
                    "You do not have permission to delete branches in this repository.",
                    "delete", "repository", repoId.toString(),
                    "You need admin access to delete branches.");
        }

        RepositoryResponse repo = repositoryService.getRepository(user, repoId);
        gitRepositoryService.deleteBranch(repo.organizationName(), repo.name(), name);
        return ResponseEntity.noContent().build();
    }

    @GetMapping("/repositories/{repoId}/tags")
    public ResponseEntity<List<TagResponse>> listTags(@PathVariable UUID repoId) {
        User user = SecurityContextHelper.getCurrentUser();
        log.debug("GET /api/repositories/{}/tags - user={}", repoId, user.getId());

        RepositoryResponse repo = repositoryService.getRepository(user, repoId);
        List<TagResponse> tags = gitRepositoryService.listTags(
                repo.organizationName(), repo.name());
        return ResponseEntity.ok(tags);
    }
}
