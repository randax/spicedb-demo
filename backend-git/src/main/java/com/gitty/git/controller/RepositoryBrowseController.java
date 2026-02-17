package com.gitty.git.controller;

import com.gitty.git.dto.*;
import com.gitty.git.entity.User;
import com.gitty.git.exception.GitPermissionException;
import com.gitty.git.repository.RepositoryRepository;
import com.gitty.git.security.SecurityContextHelper;
import com.gitty.git.service.GitRepositoryService;
import com.gitty.git.spicedb.model.AuthorizationDecision;
import com.gitty.git.spicedb.service.AuthorizationService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/repositories/{repoId}")
public class RepositoryBrowseController {

    private static final Logger log = LoggerFactory.getLogger(RepositoryBrowseController.class);

    private final GitRepositoryService gitRepositoryService;
    private final AuthorizationService authorizationService;
    private final RepositoryRepository repositoryRepository;

    public RepositoryBrowseController(GitRepositoryService gitRepositoryService,
                                      AuthorizationService authorizationService,
                                      RepositoryRepository repositoryRepository) {
        this.gitRepositoryService = gitRepositoryService;
        this.authorizationService = authorizationService;
        this.repositoryRepository = repositoryRepository;
    }

    @GetMapping("/tree")
    public ResponseEntity<List<FileTreeNode>> listFiles(@PathVariable UUID repoId,
                                                        @RequestParam(defaultValue = "main") String ref,
                                                        @RequestParam(defaultValue = "") String path) {
        User user = SecurityContextHelper.getCurrentUser();
        checkPermission(user, "pull", repoId);

        var repo = repositoryRepository.findById(repoId)
                .orElseThrow(() -> new RuntimeException("Repository not found: " + repoId));
        String orgName = repo.getOrganization().getName();
        String repoName = repo.getName();

        List<GitRepositoryService.FileTreeEntry> entries = gitRepositoryService.listFiles(
                orgName, repoName, ref, path);

        List<FileTreeNode> nodes = entries.stream()
                .map(e -> new FileTreeNode(e.name(), e.path(), e.type(), e.size(), e.sha(), e.mode()))
                .toList();

        return ResponseEntity.ok(nodes);
    }

    @GetMapping("/blob")
    public ResponseEntity<FileContentResponse> getFileContent(@PathVariable UUID repoId,
                                                              @RequestParam(defaultValue = "main") String ref,
                                                              @RequestParam String path) {
        User user = SecurityContextHelper.getCurrentUser();
        checkPermission(user, "pull", repoId);

        var repo = repositoryRepository.findById(repoId)
                .orElseThrow(() -> new RuntimeException("Repository not found: " + repoId));
        String orgName = repo.getOrganization().getName();
        String repoName = repo.getName();

        GitRepositoryService.FileContent content = gitRepositoryService.getFileContent(
                orgName, repoName, ref, path);

        return ResponseEntity.ok(new FileContentResponse(
                content.path(), content.content(), content.size(), content.encoding()));
    }

    @GetMapping("/commits")
    public ResponseEntity<List<CommitResponse>> listCommits(@PathVariable UUID repoId,
                                                            @RequestParam(defaultValue = "main") String ref,
                                                            @RequestParam(defaultValue = "20") int limit) {
        User user = SecurityContextHelper.getCurrentUser();
        checkPermission(user, "pull", repoId);

        var repo = repositoryRepository.findById(repoId)
                .orElseThrow(() -> new RuntimeException("Repository not found: " + repoId));
        String orgName = repo.getOrganization().getName();
        String repoName = repo.getName();

        List<GitRepositoryService.CommitInfo> commits = gitRepositoryService.listCommits(
                orgName, repoName, ref, limit);

        List<CommitResponse> responses = commits.stream()
                .map(c -> new CommitResponse(c.sha(), c.message(), c.author(),
                        c.authorEmail(), c.date(), c.parentShas()))
                .toList();

        return ResponseEntity.ok(responses);
    }

    @GetMapping("/commits/{sha}")
    public ResponseEntity<CommitResponse> getCommit(@PathVariable UUID repoId,
                                                    @PathVariable String sha) {
        User user = SecurityContextHelper.getCurrentUser();
        checkPermission(user, "pull", repoId);

        var repo = repositoryRepository.findById(repoId)
                .orElseThrow(() -> new RuntimeException("Repository not found: " + repoId));
        String orgName = repo.getOrganization().getName();
        String repoName = repo.getName();

        GitRepositoryService.CommitInfo commit = gitRepositoryService.getCommit(orgName, repoName, sha);

        return ResponseEntity.ok(new CommitResponse(
                commit.sha(), commit.message(), commit.author(),
                commit.authorEmail(), commit.date(), commit.parentShas()));
    }

    @GetMapping("/branches")
    public ResponseEntity<List<BranchResponse>> listBranches(@PathVariable UUID repoId) {
        User user = SecurityContextHelper.getCurrentUser();
        checkPermission(user, "pull", repoId);

        var repo = repositoryRepository.findById(repoId)
                .orElseThrow(() -> new RuntimeException("Repository not found: " + repoId));
        String orgName = repo.getOrganization().getName();
        String repoName = repo.getName();

        List<GitRepositoryService.BranchInfo> branches = gitRepositoryService.listBranches(
                orgName, repoName, repo.getDefaultBranch());

        List<BranchResponse> responses = branches.stream()
                .map(b -> new BranchResponse(b.name(), b.commitSha(), b.isDefault()))
                .toList();

        return ResponseEntity.ok(responses);
    }

    @GetMapping("/tags")
    public ResponseEntity<List<TagResponse>> listTags(@PathVariable UUID repoId) {
        User user = SecurityContextHelper.getCurrentUser();
        checkPermission(user, "pull", repoId);

        var repo = repositoryRepository.findById(repoId)
                .orElseThrow(() -> new RuntimeException("Repository not found: " + repoId));
        String orgName = repo.getOrganization().getName();
        String repoName = repo.getName();

        List<GitRepositoryService.TagInfo> tags = gitRepositoryService.listTags(orgName, repoName);

        List<TagResponse> responses = tags.stream()
                .map(t -> new TagResponse(t.name(), t.commitSha(), t.message()))
                .toList();

        return ResponseEntity.ok(responses);
    }

    private void checkPermission(User user, String permission, UUID repoId) {
        AuthorizationDecision decision = authorizationService.check(
                user.getId().toString(), permission, "repository", repoId.toString());
        if (!decision.isAllowed()) {
            throw new GitPermissionException(decision);
        }
    }
}
