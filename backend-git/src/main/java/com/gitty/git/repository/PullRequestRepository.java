package com.gitty.git.repository;

import com.gitty.git.entity.PullRequest;
import com.gitty.git.entity.PullRequestStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface PullRequestRepository extends JpaRepository<PullRequest, UUID> {

    List<PullRequest> findByRepositoryId(UUID repositoryId);

    List<PullRequest> findByAuthorId(UUID authorId);

    Optional<PullRequest> findByRepositoryIdAndPrNumber(UUID repositoryId, Integer prNumber);

    List<PullRequest> findByStatus(PullRequestStatus status);
}
