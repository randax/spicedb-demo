package com.gitty.git.service;

import org.eclipse.jgit.dircache.*;
import org.eclipse.jgit.lib.*;
import org.eclipse.jgit.revwalk.RevCommit;
import org.eclipse.jgit.revwalk.RevTree;
import org.eclipse.jgit.revwalk.RevWalk;
import org.eclipse.jgit.storage.file.FileRepositoryBuilder;
import org.eclipse.jgit.treewalk.TreeWalk;
import org.eclipse.jgit.treewalk.filter.PathFilter;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Instant;
import java.util.*;
import java.util.stream.Stream;

@Service
public class GitRepositoryService {

    private static final Logger log = LoggerFactory.getLogger(GitRepositoryService.class);

    private final Path storagePath;

    public GitRepositoryService(@Value("${gitty.git.repo-path}") String storagePath) {
        this.storagePath = Path.of(storagePath);
    }

    public void initializeRepository(UUID orgId, String orgName, String repoName, boolean withReadme) {
        Path repoPath = resolveRepoPath(orgName, repoName);
        log.info("Initializing git repository: orgId={}, path={}", orgId, repoPath);

        try {
            Files.createDirectories(repoPath);

            try (Repository repo = new FileRepositoryBuilder()
                    .setGitDir(repoPath.toFile())
                    .setBare()
                    .build()) {
                repo.create(true);
                log.info("Bare git repository created: path={}", repoPath);

                if (withReadme) {
                    createInitialCommit(repo, repoName);
                }
            }
        } catch (IOException e) {
            log.error("Failed to initialize git repository: path={}", repoPath, e);
            throw new RuntimeException("Failed to initialize git repository", e);
        }
    }

    public void deleteRepository(String orgName, String repoName) {
        Path repoPath = resolveRepoPath(orgName, repoName);
        log.info("Deleting git repository: path={}", repoPath);

        try {
            if (Files.exists(repoPath)) {
                deleteDirectory(repoPath);
                log.info("Git repository deleted: path={}", repoPath);
            } else {
                log.warn("Git repository does not exist, skipping delete: path={}", repoPath);
            }
        } catch (IOException e) {
            log.error("Failed to delete git repository: path={}", repoPath, e);
            throw new RuntimeException("Failed to delete git repository", e);
        }
    }

    public Repository openRepository(String orgName, String repoName) {
        Path repoPath = resolveRepoPath(orgName, repoName);
        try {
            return new FileRepositoryBuilder()
                    .setGitDir(repoPath.toFile())
                    .setMustExist(true)
                    .build();
        } catch (IOException e) {
            log.error("Failed to open git repository: path={}", repoPath, e);
            throw new RuntimeException("Git repository not found: " + orgName + "/" + repoName, e);
        }
    }

    public Path resolveRepoPath(String orgName, String repoName) {
        return storagePath.resolve(orgName).resolve(repoName + ".git");
    }

    public List<FileTreeEntry> listFiles(String orgName, String repoName, String ref, String path) {
        log.debug("Listing files: org={}, repo={}, ref={}, path={}", orgName, repoName, ref, path);

        try (Repository repo = openRepository(orgName, repoName)) {
            ObjectId commitId = resolveRef(repo, ref);
            if (commitId == null) {
                return List.of();
            }

            try (RevWalk revWalk = new RevWalk(repo)) {
                RevCommit commit = revWalk.parseCommit(commitId);
                RevTree tree = commit.getTree();

                List<FileTreeEntry> nodes = new ArrayList<>();

                try (TreeWalk treeWalk = new TreeWalk(repo)) {
                    treeWalk.addTree(tree);
                    treeWalk.setRecursive(false);

                    if (path != null && !path.isEmpty() && !path.equals("/")) {
                        String normalizedPath = path.startsWith("/") ? path.substring(1) : path;
                        if (normalizedPath.endsWith("/")) {
                            normalizedPath = normalizedPath.substring(0, normalizedPath.length() - 1);
                        }
                        treeWalk.setFilter(PathFilter.create(normalizedPath));
                        while (treeWalk.next()) {
                            if (treeWalk.isSubtree() && treeWalk.getPathString().equals(normalizedPath)) {
                                treeWalk.enterSubtree();
                                break;
                            }
                        }
                    }

                    while (treeWalk.next()) {
                        String entryPath = treeWalk.getPathString();
                        String entryName = treeWalk.getNameString();
                        String type = treeWalk.isSubtree() ? "directory" : "file";

                        Long size = null;
                        String sha = treeWalk.getObjectId(0).getName();
                        if ("file".equals(type)) {
                            ObjectLoader loader = repo.open(treeWalk.getObjectId(0));
                            size = loader.getSize();
                        }

                        nodes.add(new FileTreeEntry(entryName, entryPath, type, size, sha,
                                treeWalk.getFileMode(0).toString()));
                    }
                }

                return nodes;
            }
        } catch (IOException e) {
            log.error("Failed to list files: org={}, repo={}, ref={}, path={}", orgName, repoName, ref, path, e);
            throw new RuntimeException("Failed to list files", e);
        }
    }

    public FileContent getFileContent(String orgName, String repoName, String ref, String filePath) {
        log.debug("Getting file content: org={}, repo={}, ref={}, path={}", orgName, repoName, ref, filePath);

        try (Repository repo = openRepository(orgName, repoName)) {
            ObjectId commitId = resolveRef(repo, ref);
            if (commitId == null) {
                throw new RuntimeException("Ref not found: " + ref);
            }

            try (RevWalk revWalk = new RevWalk(repo)) {
                RevCommit commit = revWalk.parseCommit(commitId);
                RevTree tree = commit.getTree();

                String normalizedPath = filePath.startsWith("/") ? filePath.substring(1) : filePath;

                try (TreeWalk treeWalk = TreeWalk.forPath(repo, normalizedPath, tree)) {
                    if (treeWalk == null) {
                        throw new RuntimeException("File not found: " + filePath);
                    }

                    ObjectLoader loader = repo.open(treeWalk.getObjectId(0));
                    byte[] bytes = loader.getBytes();
                    String content = new String(bytes, StandardCharsets.UTF_8);

                    return new FileContent(filePath, content, loader.getSize(), "utf-8");
                }
            }
        } catch (IOException e) {
            log.error("Failed to get file content: org={}, repo={}, ref={}, path={}", orgName, repoName, ref, filePath, e);
            throw new RuntimeException("Failed to get file content", e);
        }
    }

    public List<CommitInfo> listCommits(String orgName, String repoName, String ref, int limit) {
        log.debug("Listing commits: org={}, repo={}, ref={}, limit={}", orgName, repoName, ref, limit);

        try (Repository repo = openRepository(orgName, repoName)) {
            ObjectId commitId = resolveRef(repo, ref);
            if (commitId == null) {
                return List.of();
            }

            try (RevWalk revWalk = new RevWalk(repo)) {
                revWalk.markStart(revWalk.parseCommit(commitId));

                List<CommitInfo> commits = new ArrayList<>();
                int count = 0;
                for (RevCommit commit : revWalk) {
                    if (count >= limit) break;
                    commits.add(mapCommit(commit));
                    count++;
                }
                return commits;
            }
        } catch (IOException e) {
            log.error("Failed to list commits: org={}, repo={}, ref={}", orgName, repoName, ref, e);
            throw new RuntimeException("Failed to list commits", e);
        }
    }

    public CommitInfo getCommit(String orgName, String repoName, String sha) {
        log.debug("Getting commit: org={}, repo={}, sha={}", orgName, repoName, sha);

        try (Repository repo = openRepository(orgName, repoName)) {
            ObjectId commitId = ObjectId.fromString(sha);

            try (RevWalk revWalk = new RevWalk(repo)) {
                RevCommit commit = revWalk.parseCommit(commitId);
                return mapCommit(commit);
            }
        } catch (IOException e) {
            log.error("Failed to get commit: org={}, repo={}, sha={}", orgName, repoName, sha, e);
            throw new RuntimeException("Failed to get commit", e);
        }
    }

    public List<BranchInfo> listBranches(String orgName, String repoName, String defaultBranch) {
        log.debug("Listing branches: org={}, repo={}", orgName, repoName);

        try (Repository repo = openRepository(orgName, repoName)) {
            List<BranchInfo> branches = new ArrayList<>();

            Map<String, Ref> refs = repo.getRefDatabase().getRefs(Constants.R_HEADS);
            for (Map.Entry<String, Ref> entry : refs.entrySet()) {
                String branchName = entry.getKey();
                Ref ref = entry.getValue();
                ObjectId objectId = ref.getObjectId();
                String commitSha = objectId != null ? objectId.getName() : null;
                boolean isDefault = branchName.equals(defaultBranch);
                branches.add(new BranchInfo(branchName, commitSha, isDefault));
            }

            return branches;
        } catch (IOException e) {
            log.error("Failed to list branches: org={}, repo={}", orgName, repoName, e);
            throw new RuntimeException("Failed to list branches", e);
        }
    }

    public List<TagInfo> listTags(String orgName, String repoName) {
        log.debug("Listing tags: org={}, repo={}", orgName, repoName);

        try (Repository repo = openRepository(orgName, repoName)) {
            List<TagInfo> tags = new ArrayList<>();

            Map<String, Ref> refs = repo.getRefDatabase().getRefs(Constants.R_TAGS);
            for (Map.Entry<String, Ref> entry : refs.entrySet()) {
                String tagName = entry.getKey();
                Ref ref = entry.getValue();
                ObjectId objectId = ref.getPeeledObjectId() != null
                        ? ref.getPeeledObjectId()
                        : ref.getObjectId();
                String commitSha = objectId != null ? objectId.getName() : null;
                tags.add(new TagInfo(tagName, commitSha, null));
            }

            return tags;
        } catch (IOException e) {
            log.error("Failed to list tags: org={}, repo={}", orgName, repoName, e);
            throw new RuntimeException("Failed to list tags", e);
        }
    }

    public BranchInfo createBranch(String orgName, String repoName, String branchName, String fromRef) {
        log.info("Creating branch: org={}, repo={}, branch={}, fromRef={}", orgName, repoName, branchName, fromRef);

        try (Repository repo = openRepository(orgName, repoName)) {
            ObjectId startPoint = resolveRef(repo, fromRef);
            if (startPoint == null) {
                throw new RuntimeException("Ref not found: " + fromRef);
            }

            String refName = Constants.R_HEADS + branchName;
            RefUpdate refUpdate = repo.updateRef(refName);
            refUpdate.setNewObjectId(startPoint);
            refUpdate.setExpectedOldObjectId(ObjectId.zeroId());
            RefUpdate.Result result = refUpdate.update();

            if (result != RefUpdate.Result.NEW) {
                throw new RuntimeException("Failed to create branch '" + branchName + "': " + result);
            }

            log.info("Branch created: branch={}, commitSha={}", branchName, startPoint.getName());
            return new BranchInfo(branchName, startPoint.getName(), false);
        } catch (IOException e) {
            log.error("Failed to create branch: org={}, repo={}, branch={}", orgName, repoName, branchName, e);
            throw new RuntimeException("Failed to create branch", e);
        }
    }

    public void deleteBranch(String orgName, String repoName, String branchName) {
        log.info("Deleting branch: org={}, repo={}, branch={}", orgName, repoName, branchName);

        try (Repository repo = openRepository(orgName, repoName)) {
            String refName = Constants.R_HEADS + branchName;
            RefUpdate refUpdate = repo.updateRef(refName);
            refUpdate.setForceUpdate(true);
            RefUpdate.Result result = refUpdate.delete();

            if (result != RefUpdate.Result.FORCED && result != RefUpdate.Result.FAST_FORWARD) {
                throw new RuntimeException("Failed to delete branch '" + branchName + "': " + result);
            }

            log.info("Branch deleted: branch={}", branchName);
        } catch (IOException e) {
            log.error("Failed to delete branch: org={}, repo={}, branch={}", orgName, repoName, branchName, e);
            throw new RuntimeException("Failed to delete branch", e);
        }
    }

    public CommitInfo createFile(String orgName, String repoName, String branch, String filePath,
                                 String content, String commitMessage, String authorName, String authorEmail) {
        log.info("Creating file: org={}, repo={}, branch={}, path={}", orgName, repoName, branch, filePath);

        try (Repository repo = openRepository(orgName, repoName)) {
            ObjectId headId = resolveRef(repo, branch);
            if (headId == null) {
                throw new RuntimeException("Branch not found: " + branch);
            }

            ObjectInserter inserter = repo.newObjectInserter();

            try (RevWalk revWalk = new RevWalk(repo)) {
                RevCommit headCommit = revWalk.parseCommit(headId);
                RevTree headTree = headCommit.getTree();

                byte[] fileBytes = content.getBytes(StandardCharsets.UTF_8);
                ObjectId blobId = inserter.insert(Constants.OBJ_BLOB, fileBytes);

                ObjectId newTreeId = insertIntoTree(repo, inserter, headTree, filePath, blobId);

                CommitBuilder commitBuilder = new CommitBuilder();
                commitBuilder.setTreeId(newTreeId);
                commitBuilder.setParentId(headId);
                commitBuilder.setAuthor(new PersonIdent(authorName, authorEmail));
                commitBuilder.setCommitter(new PersonIdent(authorName, authorEmail));
                commitBuilder.setMessage(commitMessage);

                ObjectId commitId = inserter.insert(commitBuilder);
                inserter.flush();

                RefUpdate refUpdate = repo.updateRef(Constants.R_HEADS + branch);
                refUpdate.setNewObjectId(commitId);
                refUpdate.setExpectedOldObjectId(headId);
                RefUpdate.Result result = refUpdate.update();

                if (result != RefUpdate.Result.FAST_FORWARD && result != RefUpdate.Result.NEW) {
                    throw new RuntimeException("Failed to update branch ref: " + result);
                }

                RevCommit newCommit = revWalk.parseCommit(commitId);
                log.info("File created: path={}, commitId={}", filePath, commitId.getName());
                return mapCommit(newCommit);
            }
        } catch (IOException e) {
            log.error("Failed to create file: org={}, repo={}, path={}", orgName, repoName, filePath, e);
            throw new RuntimeException("Failed to create file", e);
        }
    }

    public CommitInfo updateFile(String orgName, String repoName, String branch, String filePath,
                                 String content, String commitMessage, String authorName, String authorEmail) {
        return createFile(orgName, repoName, branch, filePath, content, commitMessage, authorName, authorEmail);
    }

    public CommitInfo deleteFile(String orgName, String repoName, String branch, String filePath,
                                 String commitMessage, String authorName, String authorEmail) {
        log.info("Deleting file: org={}, repo={}, branch={}, path={}", orgName, repoName, branch, filePath);

        try (Repository repo = openRepository(orgName, repoName)) {
            ObjectId headId = resolveRef(repo, branch);
            if (headId == null) {
                throw new RuntimeException("Branch not found: " + branch);
            }

            ObjectInserter inserter = repo.newObjectInserter();

            try (RevWalk revWalk = new RevWalk(repo)) {
                RevCommit headCommit = revWalk.parseCommit(headId);
                RevTree headTree = headCommit.getTree();

                ObjectId newTreeId = deleteFromTree(repo, inserter, headTree, filePath);

                CommitBuilder commitBuilder = new CommitBuilder();
                commitBuilder.setTreeId(newTreeId);
                commitBuilder.setParentId(headId);
                commitBuilder.setAuthor(new PersonIdent(authorName, authorEmail));
                commitBuilder.setCommitter(new PersonIdent(authorName, authorEmail));
                commitBuilder.setMessage(commitMessage);

                ObjectId commitId = inserter.insert(commitBuilder);
                inserter.flush();

                RefUpdate refUpdate = repo.updateRef(Constants.R_HEADS + branch);
                refUpdate.setNewObjectId(commitId);
                refUpdate.setExpectedOldObjectId(headId);
                RefUpdate.Result result = refUpdate.update();

                if (result != RefUpdate.Result.FAST_FORWARD && result != RefUpdate.Result.NEW) {
                    throw new RuntimeException("Failed to update branch ref: " + result);
                }

                RevCommit newCommit = revWalk.parseCommit(commitId);
                log.info("File deleted: path={}, commitId={}", filePath, commitId.getName());
                return mapCommit(newCommit);
            }
        } catch (IOException e) {
            log.error("Failed to delete file: org={}, repo={}, path={}", orgName, repoName, filePath, e);
            throw new RuntimeException("Failed to delete file", e);
        }
    }

    private ObjectId insertIntoTree(Repository repo, ObjectInserter inserter, RevTree baseTree,
                                    String filePath, ObjectId blobId) throws IOException {
        String normalizedPath = filePath.startsWith("/") ? filePath.substring(1) : filePath;

        DirCache cache = DirCache.newInCore();
        DirCacheBuilder builder = cache.builder();

        try (ObjectReader reader = repo.newObjectReader()) {
            builder.addTree(new byte[0], DirCacheEntry.STAGE_0, reader, baseTree);
        }
        builder.finish();

        DirCacheEditor editor = cache.editor();
        editor.add(new DirCacheEditor.PathEdit(normalizedPath) {
            @Override
            public void apply(DirCacheEntry ent) {
                ent.setFileMode(FileMode.REGULAR_FILE);
                ent.setObjectId(blobId);
            }
        });
        editor.finish();

        return cache.writeTree(inserter);
    }

    private ObjectId deleteFromTree(Repository repo, ObjectInserter inserter, RevTree baseTree,
                                    String filePath) throws IOException {
        String normalizedPath = filePath.startsWith("/") ? filePath.substring(1) : filePath;

        DirCache cache = DirCache.newInCore();
        DirCacheBuilder builder = cache.builder();

        try (ObjectReader reader = repo.newObjectReader()) {
            builder.addTree(new byte[0], DirCacheEntry.STAGE_0, reader, baseTree);
        }
        builder.finish();

        DirCacheEditor editor = cache.editor();
        editor.add(new DirCacheEditor.DeletePath(normalizedPath));
        editor.finish();

        return cache.writeTree(inserter);
    }

    private void createInitialCommit(Repository repo, String repoName) {
        log.debug("Creating initial commit with README.md for repository: {}", repoName);

        try {
            ObjectInserter inserter = repo.newObjectInserter();

            byte[] readmeContent = ("# " + repoName + "\n").getBytes(StandardCharsets.UTF_8);
            ObjectId blobId = inserter.insert(Constants.OBJ_BLOB, readmeContent);

            TreeFormatter treeFormatter = new TreeFormatter();
            treeFormatter.append("README.md", FileMode.REGULAR_FILE, blobId);
            ObjectId treeId = inserter.insert(treeFormatter);

            CommitBuilder commitBuilder = new CommitBuilder();
            commitBuilder.setTreeId(treeId);
            commitBuilder.setAuthor(new PersonIdent("Gitty", "gitty@example.com"));
            commitBuilder.setCommitter(new PersonIdent("Gitty", "gitty@example.com"));
            commitBuilder.setMessage("Initial commit");

            ObjectId commitId = inserter.insert(commitBuilder);
            inserter.flush();

            RefUpdate refUpdate = repo.updateRef("refs/heads/main");
            refUpdate.setNewObjectId(commitId);
            refUpdate.setExpectedOldObjectId(ObjectId.zeroId());
            refUpdate.update();

            RefUpdate headUpdate = repo.updateRef(Constants.HEAD);
            headUpdate.link("refs/heads/main");

            log.debug("Initial commit created: commitId={}", commitId.getName());
        } catch (IOException e) {
            log.error("Failed to create initial commit for repository: {}", repoName, e);
            throw new RuntimeException("Failed to create initial commit", e);
        }
    }

    private void deleteDirectory(Path path) throws IOException {
        try (Stream<Path> walk = Files.walk(path)) {
            walk.sorted(Comparator.reverseOrder())
                    .forEach(p -> {
                        try {
                            Files.delete(p);
                        } catch (IOException e) {
                            throw new RuntimeException("Failed to delete: " + p, e);
                        }
                    });
        }
    }

    private ObjectId resolveRef(Repository repo, String ref) throws IOException {
        ObjectId objectId = repo.resolve(ref);
        if (objectId == null) {
            objectId = repo.resolve("refs/heads/" + ref);
        }
        if (objectId == null) {
            objectId = repo.resolve("refs/tags/" + ref);
        }
        return objectId;
    }

    private CommitInfo mapCommit(RevCommit commit) {
        PersonIdent author = commit.getAuthorIdent();
        List<String> parentShas = new ArrayList<>();
        for (RevCommit parent : commit.getParents()) {
            parentShas.add(parent.getId().getName());
        }
        return new CommitInfo(
                commit.getId().getName(),
                commit.getFullMessage(),
                author.getName(),
                author.getEmailAddress(),
                Instant.ofEpochSecond(commit.getCommitTime()).toString(),
                parentShas
        );
    }

    public record FileTreeEntry(String name, String path, String type, Long size, String sha, String mode) {}
    public record FileContent(String path, String content, long size, String encoding) {}
    public record CommitInfo(String sha, String message, String author, String authorEmail, String date, List<String> parentShas) {}
    public record BranchInfo(String name, String commitSha, boolean isDefault) {}
    public record TagInfo(String name, String commitSha, String message) {}
}
