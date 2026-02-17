package com.gitty.api.service;

import com.gitty.api.entity.PRReview;
import com.gitty.api.entity.PullRequest;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.util.Map;

@Service
public class NotificationService {

    private static final Logger log = LoggerFactory.getLogger(NotificationService.class);

    private final SimpMessagingTemplate messagingTemplate;

    public NotificationService(SimpMessagingTemplate messagingTemplate) {
        this.messagingTemplate = messagingTemplate;
    }

    public void notifyPRCreated(PullRequest pr) {
        String destination = "/topic/repository/" + pr.getRepository().getId() + "/prs";
        Map<String, Object> event = buildEvent("pr_created", pr);
        log.debug("Sending PR created notification: destination={}, prId={}", destination, pr.getId());
        messagingTemplate.convertAndSend(destination, (Object) event);
    }

    public void notifyReviewSubmitted(PullRequest pr, PRReview review) {
        // Notify the PR author
        String userDestination = "/queue/user/" + pr.getAuthor().getId() + "/notifications";
        Map<String, Object> event = Map.of(
                "type", "review_submitted",
                "pullRequestId", pr.getId().toString(),
                "prNumber", pr.getPrNumber(),
                "reviewerId", review.getReviewer().getId().toString(),
                "reviewerUsername", review.getReviewer().getUsername(),
                "reviewStatus", review.getStatus().name(),
                "timestamp", Instant.now().toString()
        );
        log.debug("Sending review notification: destination={}, prId={}", userDestination, pr.getId());
        messagingTemplate.convertAndSend(userDestination, (Object) event);

        // Also notify the repository topic
        String repoDestination = "/topic/repository/" + pr.getRepository().getId() + "/prs";
        messagingTemplate.convertAndSend(repoDestination, (Object) Map.of(
                "type", "review_submitted",
                "pullRequestId", pr.getId().toString(),
                "prNumber", pr.getPrNumber(),
                "timestamp", Instant.now().toString()
        ));
    }

    public void notifyPRMerged(PullRequest pr) {
        String destination = "/topic/repository/" + pr.getRepository().getId() + "/prs";
        Map<String, Object> event = buildEvent("pr_merged", pr);
        log.debug("Sending PR merged notification: destination={}, prId={}", destination, pr.getId());
        messagingTemplate.convertAndSend(destination, (Object) event);

        // Notify the PR author
        String userDestination = "/queue/user/" + pr.getAuthor().getId() + "/notifications";
        messagingTemplate.convertAndSend(userDestination, (Object) event);
    }

    public void notifyPRClosed(PullRequest pr) {
        String destination = "/topic/repository/" + pr.getRepository().getId() + "/prs";
        Map<String, Object> event = buildEvent("pr_closed", pr);
        log.debug("Sending PR closed notification: destination={}, prId={}", destination, pr.getId());
        messagingTemplate.convertAndSend(destination, (Object) event);
    }

    public void notifyReviewDismissed(PullRequest pr, PRReview review) {
        String userDestination = "/queue/user/" + review.getReviewer().getId() + "/notifications";
        Map<String, Object> event = Map.of(
                "type", "review_dismissed",
                "pullRequestId", pr.getId().toString(),
                "prNumber", pr.getPrNumber(),
                "timestamp", Instant.now().toString()
        );
        log.debug("Sending review dismissed notification: prId={}, reviewerId={}", pr.getId(), review.getReviewer().getId());
        messagingTemplate.convertAndSend(userDestination, (Object) event);
    }

    private Map<String, Object> buildEvent(String type, PullRequest pr) {
        return Map.of(
                "type", type,
                "pullRequestId", pr.getId().toString(),
                "prNumber", pr.getPrNumber(),
                "title", pr.getTitle(),
                "authorId", pr.getAuthor().getId().toString(),
                "authorUsername", pr.getAuthor().getUsername(),
                "timestamp", Instant.now().toString()
        );
    }
}
