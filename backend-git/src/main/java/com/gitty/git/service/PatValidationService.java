package com.gitty.git.service;

import com.gitty.git.entity.PersonalAccessToken;
import com.gitty.git.entity.User;
import com.gitty.git.repository.PersonalAccessTokenRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;

@Service
public class PatValidationService {

    private static final Logger log = LoggerFactory.getLogger(PatValidationService.class);
    private static final String TOKEN_PREFIX = "gitty_pat_";

    private final PersonalAccessTokenRepository patRepository;
    private final PasswordEncoder passwordEncoder;

    public PatValidationService(PersonalAccessTokenRepository patRepository, PasswordEncoder passwordEncoder) {
        this.patRepository = patRepository;
        this.passwordEncoder = passwordEncoder;
    }

    @Transactional
    public User validatePat(String rawToken) {
        String tokenIdPrefix = extractTokenIdPrefix(rawToken);
        if (tokenIdPrefix == null) {
            log.warn("Git PAT validation failed: invalid token format");
            throw new BadCredentialsException(
                    "Invalid Personal Access Token format.");
        }

        PersonalAccessToken pat = patRepository.findByTokenIdPrefixAndRevokedAtIsNull(tokenIdPrefix)
                .orElse(null);

        if (pat == null || !passwordEncoder.matches(rawToken, pat.getTokenHash())) {
            log.warn("Git PAT validation failed: no matching active token");
            throw new BadCredentialsException(
                    "Invalid Personal Access Token. Ensure the token has not been revoked.");
        }

        pat.setLastUsedAt(Instant.now());
        patRepository.save(pat);
        log.debug("PAT validated for git access: patId={}, userId={}", pat.getId(), pat.getUser().getId());
        return pat.getUser();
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
}
