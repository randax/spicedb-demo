package com.gitty.git.security;

import com.gitty.git.entity.User;
import com.gitty.git.service.PatValidationService;
import jakarta.servlet.FilterChain;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;

import java.util.Base64;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class PatAuthenticationFilterTest {

    @Mock
    private PatValidationService patValidationService;

    @Mock
    private HttpServletRequest request;

    @Mock
    private HttpServletResponse response;

    @Mock
    private FilterChain filterChain;

    private PatAuthenticationFilter filter;

    @BeforeEach
    void setUp() {
        SecurityContextHolder.clearContext();
        filter = new PatAuthenticationFilter(patValidationService);
    }

    @Nested
    @DisplayName("HTTP Basic Auth Extraction")
    class BasicAuthExtraction {

        @Test
        @DisplayName("Valid Basic Auth header extracts credentials and authenticates")
        void validBasicAuthHeaderAuthenticates() throws Exception {
            User user = createTestUser();
            String rawToken = "gitty_pat_testtoken";
            String encoded = Base64.getEncoder().encodeToString(("testuser:" + rawToken).getBytes());

            when(request.getHeader("Authorization")).thenReturn("Basic " + encoded);
            when(patValidationService.validatePat(rawToken)).thenReturn(user);

            filter.doFilterInternal(request, response, filterChain);

            verify(filterChain).doFilter(request, response);

            Authentication auth = SecurityContextHolder.getContext().getAuthentication();
            assertNotNull(auth);
            assertTrue(auth.isAuthenticated());
            assertEquals(user, auth.getPrincipal());
        }

        @Test
        @DisplayName("Missing Authorization header proceeds without authentication")
        void missingAuthHeaderProceeds() throws Exception {
            when(request.getHeader("Authorization")).thenReturn(null);

            filter.doFilterInternal(request, response, filterChain);

            verify(filterChain).doFilter(request, response);
            assertNull(SecurityContextHolder.getContext().getAuthentication());
        }

        @Test
        @DisplayName("Non-Basic Authorization header is ignored")
        void nonBasicAuthHeaderIsIgnored() throws Exception {
            when(request.getHeader("Authorization")).thenReturn("Bearer some-token");

            filter.doFilterInternal(request, response, filterChain);

            verify(filterChain).doFilter(request, response);
            assertNull(SecurityContextHolder.getContext().getAuthentication());
        }
    }

    @Nested
    @DisplayName("PAT Validation in Git Context")
    class PatValidationInGitContext {

        @Test
        @DisplayName("Invalid PAT clears security context and proceeds")
        void invalidPatClearsContext() throws Exception {
            String rawToken = "invalid_token";
            String encoded = Base64.getEncoder().encodeToString(("user:" + rawToken).getBytes());

            when(request.getHeader("Authorization")).thenReturn("Basic " + encoded);
            when(patValidationService.validatePat(rawToken))
                    .thenThrow(new BadCredentialsException("Invalid token"));

            filter.doFilterInternal(request, response, filterChain);

            verify(filterChain).doFilter(request, response);
            assertNull(SecurityContextHolder.getContext().getAuthentication());
        }

        @Test
        @DisplayName("Username from Basic Auth is used for logging only")
        void usernameIsForLoggingOnly() throws Exception {
            User user = createTestUser();
            String rawToken = "gitty_pat_validtoken";
            String encoded = Base64.getEncoder().encodeToString(("any-username:" + rawToken).getBytes());

            when(request.getHeader("Authorization")).thenReturn("Basic " + encoded);
            when(patValidationService.validatePat(rawToken)).thenReturn(user);

            filter.doFilterInternal(request, response, filterChain);

            // Verify PAT validation uses the password, not the username
            verify(patValidationService).validatePat(rawToken);
            verify(patValidationService, never()).validatePat("any-username");
        }
    }

    private User createTestUser() {
        User user = new User();
        user.setId(UUID.randomUUID());
        user.setZitadelId("zitadel-123");
        user.setUsername("testuser");
        user.setEmail("test@gitty.local");
        user.setDisplayName("Test User");
        return user;
    }
}
