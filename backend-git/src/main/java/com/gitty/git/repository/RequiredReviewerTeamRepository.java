package com.gitty.git.repository;

import com.gitty.git.entity.RequiredReviewerTeam;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.UUID;

@Repository
public interface RequiredReviewerTeamRepository extends JpaRepository<RequiredReviewerTeam, UUID> {

    List<RequiredReviewerTeam> findByBranchProtectionRuleId(UUID branchProtectionRuleId);
}
