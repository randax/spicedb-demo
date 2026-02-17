package com.gitty.api.service;

import com.gitty.api.entity.PersonalAccessToken;
import com.gitty.api.entity.User;
import com.gitty.api.repository.PersonalAccessTokenRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.time.Instant;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class PatServiceTest {

    @Mock
    private PersonalAccessTokenRepository patRepository;

    private PasswordEncoder passwordEncoder;
    private PatService patService;

    @BeforeEach
    void setUp() {
        passwordEncoder = new BCryptPasswordEncoder(12);
        patService = new PatService(patRepository, passwordEncoder);
    }

    @Nested
    @DisplayName("PAT Generation")
    class PatGeneration {

        @Test
        @DisplayName("Generated token starts with gitty_pat_ prefix and contains token ID prefix")
        void generatedTokenHasPrefixAndTokenId() {
            User user = createTestUser();
            when(patRepository.save(any())).thenAnswer(invocation -> {
                PersonalAccessToken pat = invocation.getArgument(0);
                pat.setId(UUID.randomUUID());
                return pat;
            });

            PatService.PatCreationResult result = patService.createPat(user, "Test Token");

            assertTrue(result.rawToken().startsWith("gitty_pat_"));
            // Token format: gitty_pat_{8-char-hex}_{base64}
            String afterPrefix = result.rawToken().substring("gitty_pat_".length());
            int separatorIndex = afterPrefix.indexOf('_');
            assertTrue(separatorIndex > 0, "Token should contain a token ID prefix separator");
            String tokenIdPrefix = afterPrefix.substring(0, separatorIndex);
            assertEquals(8, tokenIdPrefix.length(), "Token ID prefix should be 8 hex characters");
        }

        @Test
        @DisplayName("Token hash is stored using BCrypt")
        void tokenHashUsesBCrypt() {
            User user = createTestUser();
            ArgumentCaptor<PersonalAccessToken> captor = ArgumentCaptor.forClass(PersonalAccessToken.class);
            when(patRepository.save(captor.capture())).thenAnswer(invocation -> {
                PersonalAccessToken pat = invocation.getArgument(0);
                pat.setId(UUID.randomUUID());
                return pat;
            });

            PatService.PatCreationResult result = patService.createPat(user, "Test Token");

            PersonalAccessToken savedPat = captor.getValue();
            assertTrue(savedPat.getTokenHash().startsWith("$2a$12$"));
            assertTrue(passwordEncoder.matches(result.rawToken(), savedPat.getTokenHash()));
        }

        @Test
        @DisplayName("Token ID prefix is stored on the PAT entity")
        void tokenIdPrefixIsStored() {
            User user = createTestUser();
            ArgumentCaptor<PersonalAccessToken> captor = ArgumentCaptor.forClass(PersonalAccessToken.class);
            when(patRepository.save(captor.capture())).thenAnswer(invocation -> {
                PersonalAccessToken pat = invocation.getArgument(0);
                pat.setId(UUID.randomUUID());
                return pat;
            });

            patService.createPat(user, "Test Token");

            PersonalAccessToken savedPat = captor.getValue();
            assertNotNull(savedPat.getTokenIdPrefix());
            assertEquals(8, savedPat.getTokenIdPrefix().length());
        }

        @Test
        @DisplayName("Each token generation produces a unique token")
        void tokensAreUnique() {
            User user = createTestUser();
            when(patRepository.save(any())).thenAnswer(invocation -> {
                PersonalAccessToken pat = invocation.getArgument(0);
                pat.setId(UUID.randomUUID());
                return pat;
            });

            PatService.PatCreationResult result1 = patService.createPat(user, "Token 1");
            PatService.PatCreationResult result2 = patService.createPat(user, "Token 2");

            assertNotEquals(result1.rawToken(), result2.rawToken());
        }
    }

    @Nested
    @DisplayName("PAT Validation")
    class PatValidation {

        @Test
        @DisplayName("Valid token returns the associated user")
        void validTokenReturnsUser() {
            User user = createTestUser();
            String tokenIdPrefix = "abcd1234";
            String rawToken = "gitty_pat_" + tokenIdPrefix + "_testtoken123";
            String hash = passwordEncoder.encode(rawToken);

            PersonalAccessToken pat = PersonalAccessToken.builder()
                    .id(UUID.randomUUID())
                    .user(user)
                    .name("Test")
                    .tokenHash(hash)
                    .tokenIdPrefix(tokenIdPrefix)
                    .build();

            when(patRepository.findByTokenIdPrefixAndRevokedAtIsNull(tokenIdPrefix))
                    .thenReturn(Optional.of(pat));
            when(patRepository.save(any())).thenReturn(pat);

            User result = patService.validatePat(rawToken);

            assertNotNull(result);
            assertEquals(user.getId(), result.getId());
        }

        @Test
        @DisplayName("Invalid token returns null")
        void invalidTokenReturnsNull() {
            when(patRepository.findByTokenIdPrefixAndRevokedAtIsNull(anyString()))
                    .thenReturn(Optional.empty());

            User result = patService.validatePat("gitty_pat_deadbeef_invalid_token");

            assertNull(result);
        }

        @Test
        @DisplayName("Token with invalid format returns null")
        void invalidFormatReturnsNull() {
            User result = patService.validatePat("invalid_token");

            assertNull(result);
        }

        @Test
        @DisplayName("Revoked token is not returned by prefix lookup")
        void revokedTokenIsNotValid() {
            when(patRepository.findByTokenIdPrefixAndRevokedAtIsNull("abcd1234"))
                    .thenReturn(Optional.empty());

            User result = patService.validatePat("gitty_pat_abcd1234_revokedtoken");

            assertNull(result);
        }

        @Test
        @DisplayName("Validation updates lastUsedAt timestamp")
        void validationUpdatesLastUsedAt() {
            User user = createTestUser();
            String tokenIdPrefix = "abcd1234";
            String rawToken = "gitty_pat_" + tokenIdPrefix + "_timestamptest";
            String hash = passwordEncoder.encode(rawToken);

            PersonalAccessToken pat = PersonalAccessToken.builder()
                    .id(UUID.randomUUID())
                    .user(user)
                    .name("Timestamp Test")
                    .tokenHash(hash)
                    .tokenIdPrefix(tokenIdPrefix)
                    .build();

            when(patRepository.findByTokenIdPrefixAndRevokedAtIsNull(tokenIdPrefix))
                    .thenReturn(Optional.of(pat));
            when(patRepository.save(any())).thenReturn(pat);

            patService.validatePat(rawToken);

            ArgumentCaptor<PersonalAccessToken> captor = ArgumentCaptor.forClass(PersonalAccessToken.class);
            verify(patRepository).save(captor.capture());
            assertNotNull(captor.getValue().getLastUsedAt());
        }
    }

    @Nested
    @DisplayName("PAT Revocation")
    class PatRevocation {

        @Test
        @DisplayName("Owner can revoke their token")
        void ownerCanRevokeToken() {
            User user = createTestUser();
            UUID patId = UUID.randomUUID();

            PersonalAccessToken pat = PersonalAccessToken.builder()
                    .id(patId)
                    .user(user)
                    .name("To Revoke")
                    .tokenHash("hash")
                    .build();

            when(patRepository.findById(patId)).thenReturn(Optional.of(pat));
            when(patRepository.save(any())).thenReturn(pat);

            patService.revokePat(patId, user.getId());

            ArgumentCaptor<PersonalAccessToken> captor = ArgumentCaptor.forClass(PersonalAccessToken.class);
            verify(patRepository).save(captor.capture());
            assertNotNull(captor.getValue().getRevokedAt());
        }

        @Test
        @DisplayName("Non-owner cannot revoke token")
        void nonOwnerCannotRevokeToken() {
            User user = createTestUser();
            UUID patId = UUID.randomUUID();

            PersonalAccessToken pat = PersonalAccessToken.builder()
                    .id(patId)
                    .user(user)
                    .name("Not Yours")
                    .tokenHash("hash")
                    .build();

            when(patRepository.findById(patId)).thenReturn(Optional.of(pat));

            UUID otherUserId = UUID.randomUUID();
            assertThrows(IllegalArgumentException.class, () -> patService.revokePat(patId, otherUserId));
        }

        @Test
        @DisplayName("Cannot revoke already-revoked token")
        void cannotRevokeAlreadyRevokedToken() {
            User user = createTestUser();
            UUID patId = UUID.randomUUID();

            PersonalAccessToken pat = PersonalAccessToken.builder()
                    .id(patId)
                    .user(user)
                    .name("Already Revoked")
                    .tokenHash("hash")
                    .revokedAt(Instant.now())
                    .build();

            when(patRepository.findById(patId)).thenReturn(Optional.of(pat));

            assertThrows(IllegalArgumentException.class, () -> patService.revokePat(patId, user.getId()));
        }
    }

    @Nested
    @DisplayName("Token ID Prefix Extraction")
    class TokenIdPrefixExtraction {

        @Test
        @DisplayName("Extracts prefix from valid token")
        void extractsPrefixFromValidToken() {
            String prefix = PatService.extractTokenIdPrefix("gitty_pat_abcd1234_somebase64data");
            assertEquals("abcd1234", prefix);
        }

        @Test
        @DisplayName("Returns null for null token")
        void returnsNullForNull() {
            assertNull(PatService.extractTokenIdPrefix(null));
        }

        @Test
        @DisplayName("Returns null for token without gitty_pat_ prefix")
        void returnsNullForWrongPrefix() {
            assertNull(PatService.extractTokenIdPrefix("other_prefix_abcd1234_data"));
        }

        @Test
        @DisplayName("Returns null for token without separator after prefix")
        void returnsNullForNoSeparator() {
            assertNull(PatService.extractTokenIdPrefix("gitty_pat_noseparator"));
        }
    }

    private User createTestUser() {
        return User.builder()
                .id(UUID.randomUUID())
                .zitadelId("zitadel-123")
                .username("testuser")
                .email("test@gitty.local")
                .displayName("Test User")
                .build();
    }
}
