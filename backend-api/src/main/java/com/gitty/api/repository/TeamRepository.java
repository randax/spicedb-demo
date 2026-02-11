package com.gitty.api.repository;

import com.gitty.api.entity.Team;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import org.springframework.data.domain.Pageable;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface TeamRepository extends JpaRepository<Team, UUID> {

    List<Team> findByOrganizationId(UUID organizationId);

    List<Team> findByParentTeamId(UUID parentTeamId);

    Optional<Team> findByOrganizationIdAndName(UUID organizationId, String name);

    List<Team> findByNameContainingIgnoreCase(String name, Pageable pageable);
}
