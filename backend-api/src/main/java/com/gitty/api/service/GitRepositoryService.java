package com.gitty.api.service;

import com.gitty.api.dto.repository.*;
import com.gitty.api.entity.User;
import com.gitty.api.exception.NotFoundException;
import org.eclipse.jgit.api.Git;
import org.eclipse.jgit.api.MergeCommand;
import org.eclipse.jgit.api.MergeResult;
import org.eclipse.jgit.api.errors.GitAPIException;
import org.eclipse.jgit.diff.DiffEntry;
import org.eclipse.jgit.diff.DiffFormatter;
import org.eclipse.jgit.lib.*;
import org.eclipse.jgit.merge.MergeStrategy;
import org.eclipse.jgit.revwalk.RevCommit;
import org.eclipse.jgit.revwalk.RevTree;
import org.eclipse.jgit.revwalk.RevWalk;
import org.eclipse.jgit.storage.file.FileRepositoryBuilder;
import org.eclipse.jgit.treewalk.AbstractTreeIterator;
import org.eclipse.jgit.treewalk.CanonicalTreeParser;
import org.eclipse.jgit.treewalk.TreeWalk;
import org.eclipse.jgit.util.io.DisabledOutputStream;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.io.IOException;
import java.nio.ByteBuffer;
import java.nio.charset.StandardCharsets;
import java.nio.charset.CharacterCodingException;
import java.nio.charset.CharsetDecoder;
import java.nio.charset.CodingErrorAction;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Instant;
import java.util.*;
import java.util.stream.Stream;

@Service
public class GitRepositoryService {

    private static final Logger log = LoggerFactory.getLogger(GitRepositoryService.class);

    private final Path storagePath;

    public GitRepositoryService(@Value("${gitty.git.storage-path}") String storagePath) {
        this.storagePath = Path.of(storagePath);
    }

    public void initializeRepository(String orgName, String repoName, boolean withReadme) {
        Path repoPath = resolveRepoPath(orgName, repoName);
        log.info("Initializing git repository: path={}", repoPath);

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

            // Set HEAD to point to main
            RefUpdate headUpdate = repo.updateRef(Constants.HEAD);
            headUpdate.link("refs/heads/main");

            log.debug("Initial commit created: commitId={}", commitId.getName());
        } catch (IOException e) {
            log.error("Failed to create initial commit for repository: {}", repoName, e);
            throw new RuntimeException("Failed to create initial commit", e);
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

    public List<FileTreeNode> listFiles(String orgName, String repoName, String ref, String path) {
        log.debug("Listing files: org={}, repo={}, ref={}, path={}", orgName, repoName, ref, path);

        try (Repository repo = openRepository(orgName, repoName)) {
            ObjectId commitId = resolveRef(repo, ref);
            if (commitId == null) {
                return List.of();
            }

            try (RevWalk revWalk = new RevWalk(repo)) {
                RevCommit commit = revWalk.parseCommit(commitId);
                RevTree tree = commit.getTree();

                List<FileTreeNode> nodes = new ArrayList<>();

                try (TreeWalk treeWalk = new TreeWalk(repo)) {
                    treeWalk.addTree(tree);
                    treeWalk.setRecursive(false);

                    if (path != null && !path.isEmpty() && !path.equals("/")) {
                        String normalizedPath = path.startsWith("/") ? path.substring(1) : path;
                        if (normalizedPath.endsWith("/")) {
                            normalizedPath = normalizedPath.substring(0, normalizedPath.length() - 1);
                        }
                        treeWalk.setFilter(org.eclipse.jgit.treewalk.filter.PathFilter.create(normalizedPath));
                        // Walk into the directory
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
                        FileTreeNode.FileType type = treeWalk.isSubtree()
                                ? FileTreeNode.FileType.DIRECTORY
                                : FileTreeNode.FileType.FILE;

                        Long size = null;
                        if (type == FileTreeNode.FileType.FILE) {
                            ObjectLoader loader = repo.open(treeWalk.getObjectId(0));
                            size = loader.getSize();
                        }

                        nodes.add(new FileTreeNode(entryName, entryPath, type, size, null, null));
                    }
                }

                return nodes;
            }
        } catch (IOException e) {
            log.error("Failed to list files: org={}, repo={}, ref={}, path={}", orgName, repoName, ref, path, e);
            throw new RuntimeException("Failed to list files", e);
        }
    }

    public FileContentResponse getFileContent(String orgName, String repoName, String ref, String filePath) {
        log.debug("Getting file content: org={}, repo={}, ref={}, path={}", orgName, repoName, ref, filePath);

        try (Repository repo = openRepository(orgName, repoName)) {
            ObjectId commitId = resolveRef(repo, ref);
            if (commitId == null) {
                throw new NotFoundException("Ref not found: " + ref, "ref", ref);
            }

            try (RevWalk revWalk = new RevWalk(repo)) {
                RevCommit commit = revWalk.parseCommit(commitId);
                RevTree tree = commit.getTree();

                String normalizedPath = filePath.startsWith("/") ? filePath.substring(1) : filePath;

                try (TreeWalk treeWalk = TreeWalk.forPath(repo, normalizedPath, tree)) {
                    if (treeWalk == null) {
                        throw new NotFoundException("File not found: " + filePath, "file", filePath);
                    }

                    ObjectLoader loader = repo.open(treeWalk.getObjectId(0));
                    byte[] bytes = loader.getBytes();
                    if (isBinaryContent(bytes)) {
                        return new FileContentResponse(filePath, "", loader.getSize(), "binary", true);
                    }

                    String content = decodeUtf8(bytes);
                    return new FileContentResponse(filePath, content, loader.getSize(), "utf-8", false);
                }
            }
        } catch (NotFoundException e) {
            throw e;
        } catch (IOException e) {
            log.error("Failed to get file content: org={}, repo={}, ref={}, path={}", orgName, repoName, ref, filePath, e);
            throw new RuntimeException("Failed to get file content", e);
        }
    }

    private static boolean isBinaryContent(byte[] bytes) {
        if (bytes.length == 0) {
            return false;
        }

        for (byte b : bytes) {
            if (b == 0) {
                return true;
            }
        }

        CharsetDecoder decoder = StandardCharsets.UTF_8.newDecoder()
                .onMalformedInput(CodingErrorAction.REPORT)
                .onUnmappableCharacter(CodingErrorAction.REPORT);
        try {
            decoder.decode(ByteBuffer.wrap(bytes));
            return false;
        } catch (CharacterCodingException e) {
            return true;
        }
    }

    private static String decodeUtf8(byte[] bytes) {
        try {
            CharsetDecoder decoder = StandardCharsets.UTF_8.newDecoder()
                    .onMalformedInput(CodingErrorAction.REPORT)
                    .onUnmappableCharacter(CodingErrorAction.REPORT);
            return decoder.decode(ByteBuffer.wrap(bytes)).toString();
        } catch (CharacterCodingException e) {
            return "";
        }
    }

    public List<CommitResponse> listCommits(String orgName, String repoName, String ref, int limit) {
        log.debug("Listing commits: org={}, repo={}, ref={}, limit={}", orgName, repoName, ref, limit);

        try (Repository repo = openRepository(orgName, repoName)) {
            ObjectId commitId = resolveRef(repo, ref);
            if (commitId == null) {
                return List.of();
            }

            try (RevWalk revWalk = new RevWalk(repo)) {
                revWalk.markStart(revWalk.parseCommit(commitId));

                List<CommitResponse> commits = new ArrayList<>();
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

    public CommitResponse getCommit(String orgName, String repoName, String sha) {
        log.debug("Getting commit: org={}, repo={}, sha={}", orgName, repoName, sha);

        try (Repository repo = openRepository(orgName, repoName)) {
            ObjectId commitId = ObjectId.fromString(sha);

            try (RevWalk revWalk = new RevWalk(repo)) {
                RevCommit commit = revWalk.parseCommit(commitId);
                return mapCommit(commit);
            }
        } catch (org.eclipse.jgit.errors.MissingObjectException e) {
            throw new NotFoundException("Commit not found: " + sha, "commit", sha);
        } catch (IOException e) {
            log.error("Failed to get commit: org={}, repo={}, sha={}", orgName, repoName, sha, e);
            throw new RuntimeException("Failed to get commit", e);
        }
    }

    public List<BranchResponse> listBranches(String orgName, String repoName, String defaultBranch) {
        log.debug("Listing branches: org={}, repo={}", orgName, repoName);

        try (Repository repo = openRepository(orgName, repoName)) {
            List<BranchResponse> branches = new ArrayList<>();

            Map<String, Ref> refs = repo.getRefDatabase().getRefs(Constants.R_HEADS);
            for (Map.Entry<String, Ref> entry : refs.entrySet()) {
                String branchName = entry.getKey();
                Ref ref = entry.getValue();
                ObjectId objectId = ref.getObjectId();
                String commitSha = objectId != null ? objectId.getName() : null;
                boolean isDefault = branchName.equals(defaultBranch);
                branches.add(new BranchResponse(branchName, commitSha, isDefault));
            }

            return branches;
        } catch (IOException e) {
            log.error("Failed to list branches: org={}, repo={}", orgName, repoName, e);
            throw new RuntimeException("Failed to list branches", e);
        }
    }

    public List<TagResponse> listTags(String orgName, String repoName) {
        log.debug("Listing tags: org={}, repo={}", orgName, repoName);

        try (Repository repo = openRepository(orgName, repoName)) {
            List<TagResponse> tags = new ArrayList<>();

            Map<String, Ref> refs = repo.getRefDatabase().getRefs(Constants.R_TAGS);
            for (Map.Entry<String, Ref> entry : refs.entrySet()) {
                String tagName = entry.getKey();
                Ref ref = entry.getValue();
                ObjectId objectId = ref.getPeeledObjectId() != null
                        ? ref.getPeeledObjectId()
                        : ref.getObjectId();
                String commitSha = objectId != null ? objectId.getName() : null;
                tags.add(new TagResponse(tagName, commitSha, null));
            }

            return tags;
        } catch (IOException e) {
            log.error("Failed to list tags: org={}, repo={}", orgName, repoName, e);
            throw new RuntimeException("Failed to list tags", e);
        }
    }

    public BranchResponse createBranch(String orgName, String repoName, String branchName, String fromRef) {
        log.info("Creating branch: org={}, repo={}, branch={}, fromRef={}", orgName, repoName, branchName, fromRef);

        try (Repository repo = openRepository(orgName, repoName)) {
            ObjectId startPoint = resolveRef(repo, fromRef);
            if (startPoint == null) {
                throw new NotFoundException("Ref not found: " + fromRef, "ref", fromRef);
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
            return new BranchResponse(branchName, startPoint.getName(), false);
        } catch (NotFoundException e) {
            throw e;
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

    /**
     * Get list of changed files between two branches.
     */
    public List<String> getChangedFiles(String orgName, String repoName, String baseBranch, String headBranch) {
        log.debug("Getting changed files: org={}, repo={}, base={}, head={}", orgName, repoName, baseBranch, headBranch);

        try (Repository repo = openRepository(orgName, repoName)) {
            ObjectId baseId = resolveRef(repo, baseBranch);
            ObjectId headId = resolveRef(repo, headBranch);

            if (baseId == null) {
                throw new NotFoundException("Branch not found: " + baseBranch, "branch", baseBranch);
            }
            if (headId == null) {
                throw new NotFoundException("Branch not found: " + headBranch, "branch", headBranch);
            }

            try (RevWalk revWalk = new RevWalk(repo)) {
                RevCommit baseCommit = revWalk.parseCommit(baseId);
                RevCommit headCommit = revWalk.parseCommit(headId);

                AbstractTreeIterator baseTree = prepareTreeParser(repo, baseCommit);
                AbstractTreeIterator headTree = prepareTreeParser(repo, headCommit);

                try (DiffFormatter diffFormatter = new DiffFormatter(DisabledOutputStream.INSTANCE)) {
                    diffFormatter.setRepository(repo);
                    List<DiffEntry> diffs = diffFormatter.scan(baseTree, headTree);

                    List<String> changedFiles = new ArrayList<>();
                    for (DiffEntry diff : diffs) {
                        switch (diff.getChangeType()) {
                            case ADD, MODIFY, COPY:
                                changedFiles.add(diff.getNewPath());
                                break;
                            case DELETE:
                                changedFiles.add(diff.getOldPath());
                                break;
                            case RENAME:
                                changedFiles.add(diff.getOldPath());
                                changedFiles.add(diff.getNewPath());
                                break;
                        }
                    }
                    return changedFiles;
                }
            }
        } catch (NotFoundException e) {
            throw e;
        } catch (IOException e) {
            log.error("Failed to get changed files: org={}, repo={}, base={}, head={}", orgName, repoName, baseBranch, headBranch, e);
            throw new RuntimeException("Failed to get changed files", e);
        }
    }

    /**
     * Merge head branch into base branch using the specified strategy.
     *
     * @param mergeStrategy one of "merge", "squash", or "rebase"
     * @return the resulting commit SHA
     */
    public String mergeBranches(String orgName, String repoName, String baseBranch, String headBranch,
                                String mergeStrategy, User user) {
        log.info("Merging branches: org={}, repo={}, base={}, head={}, strategy={}",
                orgName, repoName, baseBranch, headBranch, mergeStrategy);

        try (Repository repo = openRepository(orgName, repoName)) {
            ObjectId baseId = resolveRef(repo, baseBranch);
            ObjectId headId = resolveRef(repo, headBranch);

            if (baseId == null) {
                throw new NotFoundException("Branch not found: " + baseBranch, "branch", baseBranch);
            }
            if (headId == null) {
                throw new NotFoundException("Branch not found: " + headBranch, "branch", headBranch);
            }

            try (RevWalk revWalk = new RevWalk(repo)) {
                RevCommit baseCommit = revWalk.parseCommit(baseId);
                RevCommit headCommit = revWalk.parseCommit(headId);

                PersonIdent committer = new PersonIdent(
                        user.getDisplayName() != null ? user.getDisplayName() : user.getUsername(),
                        user.getEmail());

                return switch (mergeStrategy) {
                    case "squash" -> performSquashMerge(repo, baseBranch, headBranch, baseCommit, headCommit, committer);
                    case "rebase" -> performRebaseMerge(repo, baseBranch, headBranch, baseCommit, headCommit, committer);
                    default -> performMergeCommit(repo, baseBranch, headBranch, baseCommit, headCommit, committer);
                };
            }
        } catch (NotFoundException e) {
            throw e;
        } catch (RuntimeException e) {
            throw e;
        } catch (IOException e) {
            log.error("Failed to {} branches: org={}, repo={}, base={}, head={}",
                    mergeStrategy, orgName, repoName, baseBranch, headBranch, e);
            throw new RuntimeException("Failed to " + mergeStrategy + " branches", e);
        }
    }

    private String performMergeCommit(Repository repo, String baseBranch, String headBranch,
                                       RevCommit baseCommit, RevCommit headCommit, PersonIdent committer)
            throws IOException {
        org.eclipse.jgit.merge.Merger merger = MergeStrategy.RECURSIVE.newMerger(repo, true);
        boolean canMerge = merger.merge(baseCommit, headCommit);

        if (!canMerge) {
            throw new RuntimeException("Merge conflict between " + baseBranch + " and " + headBranch
                    + ". Please resolve conflicts before merging.");
        }

        ObjectId mergedTreeId = merger.getResultTreeId();

        ObjectInserter inserter = repo.newObjectInserter();
        CommitBuilder commitBuilder = new CommitBuilder();
        commitBuilder.setTreeId(mergedTreeId);
        commitBuilder.setParentIds(baseCommit, headCommit);
        commitBuilder.setAuthor(committer);
        commitBuilder.setCommitter(committer);
        commitBuilder.setMessage("Merge branch '" + headBranch + "' into " + baseBranch);

        ObjectId mergeCommitId = inserter.insert(commitBuilder);
        inserter.flush();

        updateBranchRef(repo, baseBranch, mergeCommitId, baseCommit.getId());

        log.info("Merge commit completed: commitSha={}", mergeCommitId.getName());
        return mergeCommitId.getName();
    }

    private String performSquashMerge(Repository repo, String baseBranch, String headBranch,
                                       RevCommit baseCommit, RevCommit headCommit, PersonIdent committer)
            throws IOException {
        org.eclipse.jgit.merge.Merger merger = MergeStrategy.RECURSIVE.newMerger(repo, true);
        boolean canMerge = merger.merge(baseCommit, headCommit);

        if (!canMerge) {
            throw new RuntimeException("Squash merge conflict between " + baseBranch + " and " + headBranch
                    + ". Please resolve conflicts before merging.");
        }

        ObjectId mergedTreeId = merger.getResultTreeId();

        // Collect commit messages from head branch for the squash message
        StringBuilder squashMessage = new StringBuilder();
        squashMessage.append("Squash merge branch '").append(headBranch).append("' into ").append(baseBranch).append("\n\n");

        try (RevWalk walk = new RevWalk(repo)) {
            walk.markStart(walk.parseCommit(headCommit.getId()));
            walk.markUninteresting(walk.parseCommit(baseCommit.getId()));
            for (RevCommit commit : walk) {
                squashMessage.append("* ").append(commit.getShortMessage()).append("\n");
            }
        }

        // Create a single-parent commit (only base as parent)
        ObjectInserter inserter = repo.newObjectInserter();
        CommitBuilder commitBuilder = new CommitBuilder();
        commitBuilder.setTreeId(mergedTreeId);
        commitBuilder.setParentId(baseCommit);
        commitBuilder.setAuthor(committer);
        commitBuilder.setCommitter(committer);
        commitBuilder.setMessage(squashMessage.toString().trim());

        ObjectId squashCommitId = inserter.insert(commitBuilder);
        inserter.flush();

        updateBranchRef(repo, baseBranch, squashCommitId, baseCommit.getId());

        log.info("Squash merge completed: commitSha={}", squashCommitId.getName());
        return squashCommitId.getName();
    }

    private String performRebaseMerge(Repository repo, String baseBranch, String headBranch,
                                       RevCommit baseCommit, RevCommit headCommit, PersonIdent committer)
            throws IOException {
        // Collect commits from head branch that are not in base branch
        List<RevCommit> commitsToRebase = new ArrayList<>();
        try (RevWalk walk = new RevWalk(repo)) {
            walk.markStart(walk.parseCommit(headCommit.getId()));
            walk.markUninteresting(walk.parseCommit(baseCommit.getId()));
            for (RevCommit commit : walk) {
                commitsToRebase.add(commit);
            }
        }

        // Reverse to replay in chronological order (oldest first)
        Collections.reverse(commitsToRebase);

        ObjectId currentBase = baseCommit.getId();

        // Cherry-pick each commit onto the base
        for (RevCommit commit : commitsToRebase) {
            try (RevWalk walk = new RevWalk(repo)) {
                RevCommit currentBaseCommit = walk.parseCommit(currentBase);
                RevCommit parentCommit = commit.getParentCount() > 0
                        ? walk.parseCommit(commit.getParent(0).getId())
                        : null;

                org.eclipse.jgit.merge.Merger merger = MergeStrategy.RECURSIVE.newMerger(repo, true);
                boolean canMerge;

                if (parentCommit != null) {
                    // Three-way merge: base=parent, ours=currentBase, theirs=commit
                    canMerge = merger.merge(currentBaseCommit, commit);
                } else {
                    canMerge = merger.merge(currentBaseCommit, commit);
                }

                if (!canMerge) {
                    throw new RuntimeException("Rebase conflict when applying commit " + commit.getName()
                            + " onto " + baseBranch + ". Please resolve conflicts before merging.");
                }

                ObjectId rebasedTreeId = merger.getResultTreeId();

                ObjectInserter inserter = repo.newObjectInserter();
                CommitBuilder commitBuilder = new CommitBuilder();
                commitBuilder.setTreeId(rebasedTreeId);
                commitBuilder.setParentId(currentBaseCommit);
                commitBuilder.setAuthor(commit.getAuthorIdent());
                commitBuilder.setCommitter(committer);
                commitBuilder.setMessage(commit.getFullMessage());

                currentBase = inserter.insert(commitBuilder);
                inserter.flush();
            }
        }

        updateBranchRef(repo, baseBranch, currentBase, baseCommit.getId());

        log.info("Rebase merge completed: commitSha={}", currentBase.getName());
        return currentBase.getName();
    }

    private void updateBranchRef(Repository repo, String branchName, ObjectId newId, ObjectId expectedOldId)
            throws IOException {
        RefUpdate refUpdate = repo.updateRef("refs/heads/" + branchName);
        refUpdate.setNewObjectId(newId);
        refUpdate.setExpectedOldObjectId(expectedOldId);
        RefUpdate.Result result = refUpdate.update();

        if (result != RefUpdate.Result.FAST_FORWARD && result != RefUpdate.Result.NEW
                && result != RefUpdate.Result.NO_CHANGE) {
            log.warn("Ref update result for branch {}: {}", branchName, result);
        }
    }

    /**
     * Read a file's content at a specific ref.
     */
    public String readFile(String orgName, String repoName, String ref, String filePath) {
        var content = getFileContent(orgName, repoName, ref, filePath);
        return content.content();
    }

    /**
     * Check if a branch exists in the repository.
     */
    public boolean branchExists(String orgName, String repoName, String branchName) {
        try (Repository repo = openRepository(orgName, repoName)) {
            ObjectId objectId = resolveRef(repo, branchName);
            return objectId != null;
        } catch (NotFoundException e) {
            return false;
        } catch (IOException e) {
            log.error("Failed to check branch existence: org={}, repo={}, branch={}", orgName, repoName, branchName, e);
            return false;
        }
    }

    private AbstractTreeIterator prepareTreeParser(Repository repo, RevCommit commit) throws IOException {
        try (RevWalk walk = new RevWalk(repo)) {
            RevTree tree = walk.parseTree(commit.getTree().getId());
            CanonicalTreeParser treeParser = new CanonicalTreeParser();
            try (ObjectReader reader = repo.newObjectReader()) {
                treeParser.reset(reader, tree.getId());
            }
            return treeParser;
        }
    }

    private Repository openRepository(String orgName, String repoName) {
        Path repoPath = resolveRepoPath(orgName, repoName);
        try {
            return new FileRepositoryBuilder()
                    .setGitDir(repoPath.toFile())
                    .setMustExist(true)
                    .build();
        } catch (IOException e) {
            throw new NotFoundException(
                    "Git repository not found: " + orgName + "/" + repoName,
                    "git_repository", orgName + "/" + repoName);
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

    private Path resolveRepoPath(String orgName, String repoName) {
        return storagePath.resolve(orgName).resolve(repoName + ".git");
    }

    private CommitResponse mapCommit(RevCommit commit) {
        PersonIdent author = commit.getAuthorIdent();
        List<String> parentShas = new ArrayList<>();
        for (RevCommit parent : commit.getParents()) {
            parentShas.add(parent.getId().getName());
        }
        return new CommitResponse(
                commit.getId().getName(),
                commit.getFullMessage(),
                author.getName(),
                author.getEmailAddress(),
                Instant.ofEpochSecond(commit.getCommitTime()).toString(),
                parentShas
        );
    }
}
