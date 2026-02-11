package com.gitty.git.repository;

import com.gitty.git.entity.SchemaVersion;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;
import java.util.UUID;

@Repository
public interface SchemaVersionRepository extends JpaRepository<SchemaVersion, UUID> {

    Optional<SchemaVersion> findByIsCurrent(boolean isCurrent);
}
