package com.gitty.git.controller;

import com.gitty.git.dto.CommitResponse;
import com.gitty.git.dto.CreateBranchRequest;
import com.gitty.git.dto.CreateFileRequest;
import com.gitty.git.dto.BranchResponse;
import com.gitty.git.dto.UpdateFileRequest;
import com.gitty.git.entity.User;
import com.gitty.git.exception.GitPermissionException;
import com.gitty.git.repository.RepositoryRepository;
import com.gitty.git.security.SecurityContextHelper;
import com.gitty.git.service.GitRepositoryService;
import com.gitty.git.spicedb.model.AuthorizationDecision;
import com.gitty.git.spicedb.service.AuthorizationService;
import jakarta.validation.Valid;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.UUID;

@RestController
@RequestMapping("/api/repositories/{repoId}")
public class RepositoryFileController {

    private static final Logger log = LoggerFactory.getLogger(RepositoryFileController.class);

    private final GitRepositoryService gitRepositoryService;
    private final AuthorizationService authorizationService;
    private final RepositoryRepository repositoryRepository;

    public RepositoryFileController(GitRepositoryService gitRepositoryService,
                                    AuthorizationService authorizationService,
                                    RepositoryRepository repositoryRepository) {
        this.gitRepositoryService = gitRepositoryService;
        this.authorizationService = authorizationService;
        this.repositoryRepository = repositoryRepository;
    }

    @PostMapping("/files")
    public ResponseEntity<CommitResponse> createFile(@PathVariable UUID repoId,
                                                     @Valid @RequestBody CreateFileRequest request) {
        User user = SecurityContextHelper.getCurrentUser();
        checkPermission(user, "push", repoId);

        var repo = repositoryRepository.findById(repoId)
                .orElseThrow(() -> new RuntimeException("Repository not found: " + repoId));
        String orgName = repo.getOrganization().getName();
        String repoName = repo.getName();

        GitRepositoryService.CommitInfo commit = gitRepositoryService.createFile(
                orgName, repoName, request.branch(), request.path(),
                request.content(), request.message(),
                user.getDisplayName() != null ? user.getDisplayName() : user.getUsername(),
                user.getEmail());

        log.info("File created via API: repoId={}, path={}, user={}", repoId, request.path(), user.getUsername());
        return ResponseEntity.status(HttpStatus.CREATED).body(toCommitResponse(commit));
    }

    @PutMapping("/files")
    public ResponseEntity<CommitResponse> updateFile(@PathVariable UUID repoId,
                                                     @Valid @RequestBody UpdateFileRequest request) {
        User user = SecurityContextHelper.getCurrentUser();
        checkPermission(user, "push", repoId);

        var repo = repositoryRepository.findById(repoId)
                .orElseThrow(() -> new RuntimeException("Repository not found: " + repoId));
        String orgName = repo.getOrganization().getName();
        String repoName = repo.getName();

        GitRepositoryService.CommitInfo commit = gitRepositoryService.updateFile(
                orgName, repoName, request.branch(), request.path(),
                request.content(), request.message(),
                user.getDisplayName() != null ? user.getDisplayName() : user.getUsername(),
                user.getEmail());

        log.info("File updated via API: repoId={}, path={}, user={}", repoId, request.path(), user.getUsername());
        return ResponseEntity.ok(toCommitResponse(commit));
    }

    @DeleteMapping("/files")
    public ResponseEntity<CommitResponse> deleteFile(@PathVariable UUID repoId,
                                                     @RequestParam String path,
                                                     @RequestParam String message,
                                                     @RequestParam String branch) {
        User user = SecurityContextHelper.getCurrentUser();
        checkPermission(user, "push", repoId);

        var repo = repositoryRepository.findById(repoId)
                .orElseThrow(() -> new RuntimeException("Repository not found: " + repoId));
        String orgName = repo.getOrganization().getName();
        String repoName = repo.getName();

        GitRepositoryService.CommitInfo commit = gitRepositoryService.deleteFile(
                orgName, repoName, branch, path, message,
                user.getDisplayName() != null ? user.getDisplayName() : user.getUsername(),
                user.getEmail());

        log.info("File deleted via API: repoId={}, path={}, user={}", repoId, path, user.getUsername());
        return ResponseEntity.ok(toCommitResponse(commit));
    }

    @PostMapping("/branches")
    public ResponseEntity<BranchResponse> createBranch(@PathVariable UUID repoId,
                                                       @Valid @RequestBody CreateBranchRequest request) {
        User user = SecurityContextHelper.getCurrentUser();
        checkPermission(user, "push", repoId);

        var repo = repositoryRepository.findById(repoId)
                .orElseThrow(() -> new RuntimeException("Repository not found: " + repoId));
        String orgName = repo.getOrganization().getName();
        String repoName = repo.getName();

        GitRepositoryService.BranchInfo branch = gitRepositoryService.createBranch(
                orgName, repoName, request.name(), request.fromRef());

        log.info("Branch created via API: repoId={}, branch={}, user={}", repoId, request.name(), user.getUsername());
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(new BranchResponse(branch.name(), branch.commitSha(), branch.isDefault()));
    }

    @DeleteMapping("/branches/{name}")
    public ResponseEntity<Void> deleteBranch(@PathVariable UUID repoId,
                                             @PathVariable String name) {
        User user = SecurityContextHelper.getCurrentUser();
        checkPermission(user, "delete", repoId);

        var repo = repositoryRepository.findById(repoId)
                .orElseThrow(() -> new RuntimeException("Repository not found: " + repoId));
        String orgName = repo.getOrganization().getName();
        String repoName = repo.getName();

        gitRepositoryService.deleteBranch(orgName, repoName, name);

        log.info("Branch deleted via API: repoId={}, branch={}, user={}", repoId, name, user.getUsername());
        return ResponseEntity.noContent().build();
    }

    private void checkPermission(User user, String permission, UUID repoId) {
        AuthorizationDecision decision = authorizationService.check(
                user.getId().toString(), permission, "repository", repoId.toString());
        if (!decision.isAllowed()) {
            throw new GitPermissionException(decision);
        }
    }

    private CommitResponse toCommitResponse(GitRepositoryService.CommitInfo commit) {
        return new CommitResponse(
                commit.sha(), commit.message(), commit.author(),
                commit.authorEmail(), commit.date(), commit.parentShas());
    }
}
