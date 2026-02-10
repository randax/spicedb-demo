package com.gitty.api.service;

import com.gitty.api.dto.pullrequest.*;
import com.gitty.api.entity.*;
import com.gitty.api.exception.ForbiddenException;
import com.gitty.api.exception.NotFoundException;
import com.gitty.api.repository.PRReviewRepository;
import com.gitty.api.repository.PullRequestRepository;
import com.gitty.api.repository.RepositoryRepository;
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

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;

@Service
public class PullRequestService {

    private static final Logger log = LoggerFactory.getLogger(PullRequestService.class);

    private final PullRequestRepository pullRequestRepository;
    private final PRReviewRepository prReviewRepository;
    private final RepositoryRepository repositoryRepository;
    private final UserRepository userRepository;
    private final AuthorizationService authorizationService;
    private final RelationshipWriter relationshipWriter;
    private final ConsistencyHelper consistencyHelper;
    private final BranchProtectionService branchProtectionService;
    private final GitRepositoryService gitRepositoryService;
    private final NotificationService notificationService;

    public PullRequestService(PullRequestRepository pullRequestRepository,
                              PRReviewRepository prReviewRepository,
                              RepositoryRepository repositoryRepository,
                              UserRepository userRepository,
                              AuthorizationService authorizationService,
                              RelationshipWriter relationshipWriter,
                              ConsistencyHelper consistencyHelper,
                              BranchProtectionService branchProtectionService,
                              GitRepositoryService gitRepositoryService,
                              NotificationService notificationService) {
        this.pullRequestRepository = pullRequestRepository;
        this.prReviewRepository = prReviewRepository;
        this.repositoryRepository = repositoryRepository;
        this.userRepository = userRepository;
        this.authorizationService = authorizationService;
        this.relationshipWriter = relationshipWriter;
        this.consistencyHelper = consistencyHelper;
        this.branchProtectionService = branchProtectionService;
        this.gitRepositoryService = gitRepositoryService;
        this.notificationService = notificationService;
    }

    @Transactional
    public PullRequestResponse createPullRequest(User author, UUID repoId, CreatePullRequestRequest request) {
        log.info("Creating pull request: repoId={}, title={}, author={}", repoId, request.title(), author.getId());

        // Check push permission
        AuthorizationDecision decision = authorizationService.check(
                author.getId().toString(), "push", "repository", repoId.toString());

        if (!decision.isAllowed()) {
            throw new ForbiddenException(
                    "You do not have permission to create pull requests in this repository.",
                    "push", "repository", repoId.toString(),
                    "You need write (push) access to the repository to create pull requests.");
        }

        Repository repository = repositoryRepository.findById(repoId)
                .orElseThrow(() -> new NotFoundException(
                        "Repository not found: " + repoId, "repository", repoId.toString()));

        // Validate branches exist
        String orgName = repository.getOrganization().getName();
        String repoName = repository.getName();

        if (!gitRepositoryService.branchExists(orgName, repoName, request.baseBranch())) {
            throw new NotFoundException(
                    "Base branch not found: " + request.baseBranch(), "branch", request.baseBranch());
        }
        if (!gitRepositoryService.branchExists(orgName, repoName, request.headBranch())) {
            throw new NotFoundException(
                    "Head branch not found: " + request.headBranch(), "branch", request.headBranch());
        }

        // Generate next PR number
        int nextPrNumber = pullRequestRepository.findMaxPrNumberByRepositoryId(repoId)
                .map(max -> max + 1)
                .orElse(1);

        // Build entity
        PullRequest pr = PullRequest.builder()
                .id(UUID.randomUUID())
                .repository(repository)
                .prNumber(nextPrNumber)
                .title(request.title())
                .description(request.description())
                .author(author)
                .baseBranch(request.baseBranch())
                .headBranch(request.headBranch())
                .status(PullRequestStatus.open)
                .build();

        // Build SpiceDB relationships
        List<SpiceDBRelationship> relationships = new ArrayList<>();
        relationships.add(SpiceDBRelationship.builder()
                .subjectType("repository")
                .subjectId(repoId.toString())
                .relation("repository")
                .resourceType("pull_request")
                .resourceId(pr.getId().toString())
                .build());
        relationships.add(SpiceDBRelationship.builder()
                .subjectType("user")
                .subjectId(author.getId().toString())
                .relation("author")
                .resourceType("pull_request")
                .resourceId(pr.getId().toString())
                .build());

        // Add reviewer relationships
        if (request.reviewerIds() != null) {
            for (UUID reviewerId : request.reviewerIds()) {
                relationships.add(SpiceDBRelationship.builder()
                        .subjectType("user")
                        .subjectId(reviewerId.toString())
                        .relation("reviewer")
                        .resourceType("pull_request")
                        .resourceId(pr.getId().toString())
                        .build());
            }
        }

        // Use ConsistencyHelper for SpiceDB-first consistency
        PullRequest savedPr = consistencyHelper.createWithRelationships(
                () -> relationships,
                () -> pullRequestRepository.saveAndFlush(pr)
        );

        log.info("Pull request created: id={}, prNumber={}", savedPr.getId(), savedPr.getPrNumber());

        notificationService.notifyPRCreated(savedPr);

        return PullRequestResponse.fromEntity(savedPr);
    }

    public PullRequestResponse getPullRequest(User user, UUID prId) {
        log.debug("Getting pull request: prId={}, userId={}", prId, user.getId());

        PullRequest pr = pullRequestRepository.findById(prId)
                .orElseThrow(() -> new NotFoundException(
                        "Pull request not found: " + prId, "pull_request", prId.toString()));

        AuthorizationDecision decision = authorizationService.check(
                user.getId().toString(), "view", "pull_request", prId.toString());

        if (!decision.isAllowed()) {
            throw new ForbiddenException(
                    "You do not have permission to view this pull request.",
                    "view", "pull_request", prId.toString(),
                    "You need at least read access to the repository to view pull requests.");
        }

        return PullRequestResponse.fromEntity(pr);
    }

    public List<PullRequestResponse> listRepositoryPullRequests(User user, UUID repoId, PullRequestStatus status) {
        log.debug("Listing pull requests: repoId={}, status={}, userId={}", repoId, status, user.getId());

        AuthorizationDecision decision = authorizationService.check(
                user.getId().toString(), "view", "repository", repoId.toString());

        if (!decision.isAllowed()) {
            throw new ForbiddenException(
                    "You do not have permission to view pull requests in this repository.",
                    "view", "repository", repoId.toString(),
                    "You need at least read access to the repository.");
        }

        List<PullRequest> pullRequests;
        if (status != null) {
            pullRequests = pullRequestRepository.findByRepositoryIdAndStatus(repoId, status);
        } else {
            pullRequests = pullRequestRepository.findByRepositoryId(repoId);
        }

        // Bulk check view permission
        List<String> prIds = pullRequests.stream().map(pr -> pr.getId().toString()).toList();
        Map<String, AuthorizationDecision> decisions = authorizationService.checkBulk(
                user.getId().toString(), "view", "pull_request", prIds);

        return pullRequests.stream()
                .filter(pr -> {
                    AuthorizationDecision d = decisions.get(pr.getId().toString());
                    return d != null && d.isAllowed();
                })
                .map(PullRequestResponse::fromEntity)
                .toList();
    }

    @Transactional
    public PullRequestResponse updatePullRequest(User user, UUID prId, UpdatePullRequestRequest request) {
        log.info("Updating pull request: prId={}, userId={}", prId, user.getId());

        PullRequest pr = pullRequestRepository.findById(prId)
                .orElseThrow(() -> new NotFoundException(
                        "Pull request not found: " + prId, "pull_request", prId.toString()));

        AuthorizationDecision decision = authorizationService.check(
                user.getId().toString(), "close", "pull_request", prId.toString());

        if (!decision.isAllowed()) {
            throw new ForbiddenException(
                    "You do not have permission to update this pull request.",
                    "close", "pull_request", prId.toString(),
                    "Only the PR author or users with write access can update pull requests.");
        }

        if (request.title() != null) {
            pr.setTitle(request.title());
        }
        if (request.description() != null) {
            pr.setDescription(request.description());
        }

        PullRequest savedPr = pullRequestRepository.saveAndFlush(pr);
        log.info("Pull request updated: id={}", savedPr.getId());

        return PullRequestResponse.fromEntity(savedPr);
    }

    @Transactional
    public PullRequestResponse closePullRequest(User user, UUID prId) {
        log.info("Closing pull request: prId={}, userId={}", prId, user.getId());

        PullRequest pr = pullRequestRepository.findById(prId)
                .orElseThrow(() -> new NotFoundException(
                        "Pull request not found: " + prId, "pull_request", prId.toString()));

        AuthorizationDecision decision = authorizationService.check(
                user.getId().toString(), "close", "pull_request", prId.toString());

        if (!decision.isAllowed()) {
            throw new ForbiddenException(
                    "You do not have permission to close this pull request.",
                    "close", "pull_request", prId.toString(),
                    "Only the PR author or users with write access can close pull requests.");
        }

        pr.setStatus(PullRequestStatus.closed);
        PullRequest savedPr = pullRequestRepository.saveAndFlush(pr);
        log.info("Pull request closed: id={}", savedPr.getId());

        notificationService.notifyPRClosed(savedPr);

        return PullRequestResponse.fromEntity(savedPr);
    }

    @Transactional
    public ReviewResponse submitReview(User reviewer, UUID prId, CreateReviewRequest request) {
        log.info("Submitting review: prId={}, reviewerId={}, status={}", prId, reviewer.getId(), request.status());

        PullRequest pr = pullRequestRepository.findById(prId)
                .orElseThrow(() -> new NotFoundException(
                        "Pull request not found: " + prId, "pull_request", prId.toString()));

        AuthorizationDecision decision = authorizationService.check(
                reviewer.getId().toString(), "approve", "pull_request", prId.toString());

        if (!decision.isAllowed()) {
            throw new ForbiddenException(
                    "You do not have permission to review this pull request.",
                    "approve", "pull_request", prId.toString(),
                    "You need write access to the repository and cannot be the PR author to submit a review.");
        }

        PRReview review = PRReview.builder()
                .pullRequest(pr)
                .reviewer(reviewer)
                .status(request.status())
                .comment(request.comment())
                .build();

        PRReview savedReview = prReviewRepository.saveAndFlush(review);
        log.info("Review submitted: id={}, prId={}, status={}", savedReview.getId(), prId, request.status());

        notificationService.notifyReviewSubmitted(pr, savedReview);

        return ReviewResponse.fromEntity(savedReview);
    }

    public List<ReviewResponse> listReviews(User user, UUID prId) {
        log.debug("Listing reviews: prId={}, userId={}", prId, user.getId());

        AuthorizationDecision decision = authorizationService.check(
                user.getId().toString(), "view", "pull_request", prId.toString());

        if (!decision.isAllowed()) {
            throw new ForbiddenException(
                    "You do not have permission to view reviews for this pull request.",
                    "view", "pull_request", prId.toString(),
                    "You need at least read access to the repository.");
        }

        return prReviewRepository.findByPullRequestId(prId).stream()
                .map(ReviewResponse::fromEntity)
                .toList();
    }

    @Transactional
    public void dismissReview(User user, UUID prId, UUID reviewId) {
        log.info("Dismissing review: prId={}, reviewId={}, userId={}", prId, reviewId, user.getId());

        PullRequest pr = pullRequestRepository.findById(prId)
                .orElseThrow(() -> new NotFoundException(
                        "Pull request not found: " + prId, "pull_request", prId.toString()));

        // Only repository admins can dismiss reviews
        AuthorizationDecision decision = authorizationService.check(
                user.getId().toString(), "admin", "repository", pr.getRepository().getId().toString());

        if (!decision.isAllowed()) {
            throw new ForbiddenException(
                    "You do not have permission to dismiss reviews.",
                    "admin", "repository", pr.getRepository().getId().toString(),
                    "Only repository admins can dismiss reviews.");
        }

        PRReview review = prReviewRepository.findById(reviewId)
                .orElseThrow(() -> new NotFoundException(
                        "Review not found: " + reviewId, "review", reviewId.toString()));

        prReviewRepository.delete(review);
        log.info("Review dismissed: id={}", reviewId);

        notificationService.notifyReviewDismissed(pr, review);
    }

    @Transactional
    public PullRequestResponse mergePullRequest(User user, UUID prId, MergePullRequestRequest request) {
        log.info("Merging pull request: prId={}, userId={}, strategy={}", prId, user.getId(), request.mergeStrategy());

        PullRequest pr = pullRequestRepository.findById(prId)
                .orElseThrow(() -> new NotFoundException(
                        "Pull request not found: " + prId, "pull_request", prId.toString()));

        // Check merge permission
        AuthorizationDecision decision = authorizationService.check(
                user.getId().toString(), "merge", "pull_request", prId.toString());

        if (!decision.isAllowed()) {
            throw new ForbiddenException(
                    "You do not have permission to merge this pull request.",
                    "merge", "pull_request", prId.toString(),
                    "You need write access to the repository to merge pull requests.");
        }

        // Validate PR is open
        if (pr.getStatus() != PullRequestStatus.open) {
            throw new RuntimeException("Cannot merge pull request with status: " + pr.getStatus()
                    + ". Only open pull requests can be merged.");
        }

        // Validate branch protection rules
        branchProtectionService.validateMerge(pr, user);

        // Perform git merge
        Repository repository = pr.getRepository();
        String orgName = repository.getOrganization().getName();
        String repoName = repository.getName();

        String mergeSha = gitRepositoryService.mergeBranches(
                orgName, repoName,
                pr.getBaseBranch(), pr.getHeadBranch(),
                request.mergeStrategy().name(), user);

        // Update PR status
        pr.setStatus(PullRequestStatus.merged);
        pr.setMergedAt(Instant.now());
        pr.setMergedBy(user);

        PullRequest savedPr = pullRequestRepository.saveAndFlush(pr);
        log.info("Pull request merged: id={}, mergeSha={}", savedPr.getId(), mergeSha);

        notificationService.notifyPRMerged(savedPr);

        return PullRequestResponse.fromEntity(savedPr);
    }
}
