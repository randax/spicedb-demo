package com.gitty.api.controller;

import com.gitty.api.dto.pullrequest.*;
import com.gitty.api.entity.PullRequestStatus;
import com.gitty.api.entity.User;
import com.gitty.api.security.SecurityContextHelper;
import com.gitty.api.service.PullRequestService;
import jakarta.validation.Valid;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api")
public class PullRequestController {

    private static final Logger log = LoggerFactory.getLogger(PullRequestController.class);
    private final PullRequestService pullRequestService;

    public PullRequestController(PullRequestService pullRequestService) {
        this.pullRequestService = pullRequestService;
    }

    @PostMapping("/repositories/{repoId}/pulls")
    public ResponseEntity<PullRequestResponse> createPullRequest(
            @PathVariable UUID repoId,
            @Valid @RequestBody CreatePullRequestRequest request) {
        User user = SecurityContextHelper.getCurrentUser();
        log.info("POST /api/repositories/{}/pulls - user={}, title={}", repoId, user.getId(), request.title());

        PullRequestResponse response = pullRequestService.createPullRequest(user, repoId, request);
        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }

    @GetMapping("/pulls/{prId}")
    public ResponseEntity<PullRequestResponse> getPullRequest(@PathVariable UUID prId) {
        User user = SecurityContextHelper.getCurrentUser();
        log.debug("GET /api/pulls/{} - user={}", prId, user.getId());

        PullRequestResponse response = pullRequestService.getPullRequest(user, prId);
        return ResponseEntity.ok(response);
    }

    @GetMapping("/repositories/{repoId}/pulls")
    public ResponseEntity<List<PullRequestResponse>> listPullRequests(
            @PathVariable UUID repoId,
            @RequestParam(required = false) PullRequestStatus status) {
        User user = SecurityContextHelper.getCurrentUser();
        log.debug("GET /api/repositories/{}/pulls - user={}, status={}", repoId, user.getId(), status);

        List<PullRequestResponse> response = pullRequestService.listRepositoryPullRequests(user, repoId, status);
        return ResponseEntity.ok(response);
    }

    @PatchMapping("/pulls/{prId}")
    public ResponseEntity<PullRequestResponse> updatePullRequest(
            @PathVariable UUID prId,
            @Valid @RequestBody UpdatePullRequestRequest request) {
        User user = SecurityContextHelper.getCurrentUser();
        log.info("PATCH /api/pulls/{} - user={}", prId, user.getId());

        PullRequestResponse response = pullRequestService.updatePullRequest(user, prId, request);
        return ResponseEntity.ok(response);
    }

    @PostMapping("/pulls/{prId}/close")
    public ResponseEntity<PullRequestResponse> closePullRequest(@PathVariable UUID prId) {
        User user = SecurityContextHelper.getCurrentUser();
        log.info("POST /api/pulls/{}/close - user={}", prId, user.getId());

        PullRequestResponse response = pullRequestService.closePullRequest(user, prId);
        return ResponseEntity.ok(response);
    }

    @PostMapping("/pulls/{prId}/reviews")
    public ResponseEntity<ReviewResponse> submitReview(
            @PathVariable UUID prId,
            @Valid @RequestBody CreateReviewRequest request) {
        User user = SecurityContextHelper.getCurrentUser();
        log.info("POST /api/pulls/{}/reviews - user={}, status={}", prId, user.getId(), request.status());

        ReviewResponse response = pullRequestService.submitReview(user, prId, request);
        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }

    @GetMapping("/pulls/{prId}/reviews")
    public ResponseEntity<List<ReviewResponse>> listReviews(@PathVariable UUID prId) {
        User user = SecurityContextHelper.getCurrentUser();
        log.debug("GET /api/pulls/{}/reviews - user={}", prId, user.getId());

        List<ReviewResponse> response = pullRequestService.listReviews(user, prId);
        return ResponseEntity.ok(response);
    }

    @DeleteMapping("/pulls/{prId}/reviews/{reviewId}")
    public ResponseEntity<Void> dismissReview(
            @PathVariable UUID prId,
            @PathVariable UUID reviewId) {
        User user = SecurityContextHelper.getCurrentUser();
        log.info("DELETE /api/pulls/{}/reviews/{} - user={}", prId, reviewId, user.getId());

        pullRequestService.dismissReview(user, prId, reviewId);
        return ResponseEntity.noContent().build();
    }

    @PostMapping("/pulls/{prId}/merge")
    public ResponseEntity<PullRequestResponse> mergePullRequest(
            @PathVariable UUID prId,
            @Valid @RequestBody MergePullRequestRequest request) {
        User user = SecurityContextHelper.getCurrentUser();
        log.info("POST /api/pulls/{}/merge - user={}, strategy={}", prId, user.getId(), request.mergeStrategy());

        PullRequestResponse response = pullRequestService.mergePullRequest(user, prId, request);
        return ResponseEntity.ok(response);
    }
}
