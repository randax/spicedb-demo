package com.gitty.git.repository;

import com.gitty.git.entity.Repository;
import com.gitty.git.entity.RepositoryVisibility;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

@org.springframework.stereotype.Repository
public interface RepositoryRepository extends JpaRepository<Repository, UUID> {

    List<Repository> findByOrganizationId(UUID organizationId);

    Optional<Repository> findByOrganizationIdAndName(UUID organizationId, String name);

    List<Repository> findByVisibility(RepositoryVisibility visibility);
}
