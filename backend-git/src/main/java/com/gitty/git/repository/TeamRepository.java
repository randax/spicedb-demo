package com.gitty.git.repository;

import com.gitty.git.entity.Team;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface TeamRepository extends JpaRepository<Team, UUID> {

    List<Team> findByOrganizationId(UUID organizationId);

    List<Team> findByParentTeamId(UUID parentTeamId);

    Optional<Team> findByOrganizationIdAndName(UUID organizationId, String name);
}
