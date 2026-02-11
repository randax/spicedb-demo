package com.gitty.api.repository;

import com.gitty.api.entity.SchemaVersion;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface SchemaVersionRepository extends JpaRepository<SchemaVersion, UUID> {

    Optional<SchemaVersion> findByIsCurrent(boolean isCurrent);

    List<SchemaVersion> findAllByOrderByCreatedAtDesc();

    Optional<SchemaVersion> findByVersionNumber(String versionNumber);
}
