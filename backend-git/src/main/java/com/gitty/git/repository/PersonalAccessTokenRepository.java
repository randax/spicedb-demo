package com.gitty.git.repository;

import com.gitty.git.entity.PersonalAccessToken;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface PersonalAccessTokenRepository extends JpaRepository<PersonalAccessToken, UUID> {

    Optional<PersonalAccessToken> findByTokenHash(String tokenHash);

    List<PersonalAccessToken> findByUserId(UUID userId);

    List<PersonalAccessToken> findByUserIdAndRevokedAtIsNull(UUID userId);

    @EntityGraph(attributePaths = "user")
    Optional<PersonalAccessToken> findByTokenIdPrefixAndRevokedAtIsNull(String tokenIdPrefix);
}
