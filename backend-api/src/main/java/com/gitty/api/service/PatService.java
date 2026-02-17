package com.gitty.api.service;

import com.gitty.api.entity.PersonalAccessToken;
import com.gitty.api.entity.User;
import com.gitty.api.repository.PersonalAccessTokenRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.security.SecureRandom;
import java.time.Instant;
import java.util.Base64;
import java.util.HexFormat;
import java.util.List;
import java.util.UUID;

@Service
public class PatService {

    private static final Logger log = LoggerFactory.getLogger(PatService.class);
    private static final int TOKEN_BYTE_LENGTH = 32;
    private static final int PREFIX_BYTE_LENGTH = 4;
    private static final String TOKEN_PREFIX = "gitty_pat_";

    private final PersonalAccessTokenRepository patRepository;
    private final PasswordEncoder passwordEncoder;
    private final SecureRandom secureRandom = new SecureRandom();

    public PatService(PersonalAccessTokenRepository patRepository, PasswordEncoder passwordEncoder) {
        this.patRepository = patRepository;
        this.passwordEncoder = passwordEncoder;
    }

    @Transactional
    public PatCreationResult createPat(User user, String name) {
        String tokenIdPrefix = generateTokenIdPrefix();
        String rawToken = generateToken(tokenIdPrefix);
        String tokenHash = passwordEncoder.encode(rawToken);

        PersonalAccessToken pat = PersonalAccessToken.builder()
                .user(user)
                .name(name)
                .tokenHash(tokenHash)
                .tokenIdPrefix(tokenIdPrefix)
                .build();

        pat = patRepository.save(pat);
        log.info("PAT created: id={}, name={}, userId={}", pat.getId(), name, user.getId());

        return new PatCreationResult(pat, rawToken);
    }

    @Transactional(readOnly = true)
    public List<PersonalAccessToken> listUserPats(UUID userId) {
        return patRepository.findByUserId(userId);
    }

    @Transactional
    public void revokePat(UUID patId, UUID userId) {
        PersonalAccessToken pat = patRepository.findById(patId)
                .orElseThrow(() -> new IllegalArgumentException("Personal Access Token not found."));

        if (!pat.getUser().getId().equals(userId)) {
            throw new IllegalArgumentException("You can only revoke your own Personal Access Tokens.");
        }

        if (pat.getRevokedAt() != null) {
            throw new IllegalArgumentException("This token has already been revoked.");
        }

        pat.setRevokedAt(Instant.now());
        patRepository.save(pat);
        log.info("PAT revoked: id={}, userId={}", patId, userId);
    }

    @Transactional
    public User validatePat(String rawToken) {
        String tokenIdPrefix = extractTokenIdPrefix(rawToken);
        if (tokenIdPrefix == null) {
            log.warn("PAT validation failed: invalid token format");
            return null;
        }

        return patRepository.findByTokenIdPrefixAndRevokedAtIsNull(tokenIdPrefix)
                .filter(pat -> passwordEncoder.matches(rawToken, pat.getTokenHash()))
                .map(pat -> {
                    pat.setLastUsedAt(Instant.now());
                    patRepository.save(pat);
                    log.debug("PAT validated: id={}, userId={}", pat.getId(), pat.getUser().getId());
                    return pat.getUser();
                })
                .orElseGet(() -> {
                    log.warn("PAT validation failed: no matching token found");
                    return null;
                });
    }

    private String generateTokenIdPrefix() {
        byte[] prefixBytes = new byte[PREFIX_BYTE_LENGTH];
        secureRandom.nextBytes(prefixBytes);
        return HexFormat.of().formatHex(prefixBytes);
    }

    private String generateToken(String tokenIdPrefix) {
        byte[] tokenBytes = new byte[TOKEN_BYTE_LENGTH];
        secureRandom.nextBytes(tokenBytes);
        return TOKEN_PREFIX + tokenIdPrefix + "_" + Base64.getUrlEncoder().withoutPadding().encodeToString(tokenBytes);
    }

    static String extractTokenIdPrefix(String rawToken) {
        if (rawToken == null || !rawToken.startsWith(TOKEN_PREFIX)) {
            return null;
        }
        String afterPrefix = rawToken.substring(TOKEN_PREFIX.length());
        int separatorIndex = afterPrefix.indexOf('_');
        if (separatorIndex <= 0) {
            return null;
        }
        return afterPrefix.substring(0, separatorIndex);
    }

    public record PatCreationResult(PersonalAccessToken pat, String rawToken) {
    }
}
