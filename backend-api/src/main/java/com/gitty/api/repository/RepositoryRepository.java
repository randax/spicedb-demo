package com.gitty.api.repository;

import com.gitty.api.entity.Repository;
import com.gitty.api.entity.RepositoryVisibility;
import org.springframework.data.jpa.repository.JpaRepository;

import org.springframework.data.domain.Pageable;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

@org.springframework.stereotype.Repository
public interface RepositoryRepository extends JpaRepository<Repository, UUID> {

    List<Repository> findByOrganizationId(UUID organizationId);

    Optional<Repository> findByOrganizationIdAndName(UUID organizationId, String name);

    List<Repository> findByVisibility(RepositoryVisibility visibility);

    List<Repository> findByNameContainingIgnoreCase(String name, Pageable pageable);
}
