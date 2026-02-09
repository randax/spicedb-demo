package com.gitty.git.repository;

import com.gitty.git.entity.BranchProtectionRule;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.UUID;

@Repository
public interface BranchProtectionRuleRepository extends JpaRepository<BranchProtectionRule, UUID> {

    List<BranchProtectionRule> findByRepositoryId(UUID repositoryId);
}
