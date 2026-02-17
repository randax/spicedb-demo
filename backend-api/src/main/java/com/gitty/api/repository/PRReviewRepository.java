package com.gitty.api.repository;

import com.gitty.api.entity.PRReview;
import com.gitty.api.entity.PRReviewStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.UUID;

@Repository
public interface PRReviewRepository extends JpaRepository<PRReview, UUID> {

    List<PRReview> findByPullRequestId(UUID pullRequestId);

    List<PRReview> findByReviewerId(UUID reviewerId);

    List<PRReview> findByPullRequestIdAndStatus(UUID pullRequestId, PRReviewStatus status);

    long countByPullRequestIdAndStatus(UUID pullRequestId, PRReviewStatus status);
}
