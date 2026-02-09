package com.gitty.api.service;

import com.gitty.api.exception.RateLimitException;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.util.Deque;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentLinkedDeque;
import java.time.Duration;

@Service
public class PatRateLimiter {

    private static final int MAX_CREATIONS_PER_HOUR = 10;
    private static final Duration WINDOW = Duration.ofHours(1);

    private final ConcurrentHashMap<UUID, Deque<Instant>> userTimestamps = new ConcurrentHashMap<>();

    public void checkRateLimit(UUID userId) {
        Deque<Instant> timestamps = userTimestamps.computeIfAbsent(userId, k -> new ConcurrentLinkedDeque<>());
        Instant cutoff = Instant.now().minus(WINDOW);

        // Evict expired entries
        while (!timestamps.isEmpty() && timestamps.peekFirst().isBefore(cutoff)) {
            timestamps.pollFirst();
        }

        if (timestamps.size() >= MAX_CREATIONS_PER_HOUR) {
            throw new RateLimitException(
                    "PAT creation rate limit exceeded. Maximum " + MAX_CREATIONS_PER_HOUR
                            + " tokens per hour. Please wait before creating another token.");
        }

        timestamps.addLast(Instant.now());
    }
}
