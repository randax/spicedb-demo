package com.gitty.api.repository;

import com.gitty.api.entity.PullRequest;
import com.gitty.api.entity.PullRequestStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import org.springframework.data.domain.Pageable;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface PullRequestRepository extends JpaRepository<PullRequest, UUID> {

    List<PullRequest> findByRepositoryId(UUID repositoryId);

    List<PullRequest> findByRepositoryIdAndStatus(UUID repositoryId, PullRequestStatus status);

    List<PullRequest> findByAuthorId(UUID authorId);

    Optional<PullRequest> findByRepositoryIdAndPrNumber(UUID repositoryId, Integer prNumber);

    List<PullRequest> findByStatus(PullRequestStatus status);

    @Query("SELECT MAX(pr.prNumber) FROM PullRequest pr WHERE pr.repository.id = :repositoryId")
    Optional<Integer> findMaxPrNumberByRepositoryId(@Param("repositoryId") UUID repositoryId);

    List<PullRequest> findByTitleContainingIgnoreCase(String title, Pageable pageable);
}
