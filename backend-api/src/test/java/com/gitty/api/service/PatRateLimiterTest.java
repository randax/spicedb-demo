package com.gitty.api.service;

import com.gitty.api.exception.RateLimitException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

class PatRateLimiterTest {

    private PatRateLimiter rateLimiter;

    @BeforeEach
    void setUp() {
        rateLimiter = new PatRateLimiter();
    }

    @Test
    @DisplayName("Allows up to 10 PAT creations per hour")
    void allowsUpToLimit() {
        UUID userId = UUID.randomUUID();

        for (int i = 0; i < 10; i++) {
            assertDoesNotThrow(() -> rateLimiter.checkRateLimit(userId));
        }
    }

    @Test
    @DisplayName("Throws RateLimitException on 11th creation within an hour")
    void throwsOnExceedingLimit() {
        UUID userId = UUID.randomUUID();

        for (int i = 0; i < 10; i++) {
            rateLimiter.checkRateLimit(userId);
        }

        RateLimitException ex = assertThrows(RateLimitException.class,
                () -> rateLimiter.checkRateLimit(userId));
        assertTrue(ex.getMessage().contains("rate limit exceeded"));
    }

    @Test
    @DisplayName("Rate limits are per user")
    void rateLimitsArePerUser() {
        UUID user1 = UUID.randomUUID();
        UUID user2 = UUID.randomUUID();

        for (int i = 0; i < 10; i++) {
            rateLimiter.checkRateLimit(user1);
        }

        // user2 should not be rate limited
        assertDoesNotThrow(() -> rateLimiter.checkRateLimit(user2));

        // user1 should be rate limited
        assertThrows(RateLimitException.class, () -> rateLimiter.checkRateLimit(user1));
    }
}
