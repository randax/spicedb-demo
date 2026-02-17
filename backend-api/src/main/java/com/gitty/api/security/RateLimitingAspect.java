package com.gitty.api.security;

import org.aspectj.lang.ProceedingJoinPoint;
import org.aspectj.lang.annotation.Around;
import org.aspectj.lang.annotation.Aspect;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ResponseStatusException;

import java.time.Instant;
import java.util.Map;
import java.util.Queue;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentLinkedQueue;

@Aspect
@Component
public class RateLimitingAspect {

    private static final Logger log = LoggerFactory.getLogger(RateLimitingAspect.class);
    private static final int MAX_PAT_CREATIONS_PER_HOUR = 10;
    private static final long ONE_HOUR_SECONDS = 3600;

    private final Map<UUID, Queue<Instant>> patCreationTimestamps = new ConcurrentHashMap<>();

    @Around("execution(* com.gitty.api.controller.PatController.createToken(..))")
    public Object rateLimitPatCreation(ProceedingJoinPoint joinPoint) throws Throwable {
        UUID userId = SecurityContextHelper.getCurrentUserId();
        Queue<Instant> timestamps = patCreationTimestamps.computeIfAbsent(userId, k -> new ConcurrentLinkedQueue<>());

        Instant cutoff = Instant.now().minusSeconds(ONE_HOUR_SECONDS);
        timestamps.removeIf(ts -> ts.isBefore(cutoff));

        if (timestamps.size() >= MAX_PAT_CREATIONS_PER_HOUR) {
            log.warn("Rate limit exceeded for PAT creation: userId={}", userId);
            throw new ResponseStatusException(HttpStatus.TOO_MANY_REQUESTS,
                    "You have exceeded the maximum number of Personal Access Token creations (10 per hour). " +
                    "Please wait before creating another token.");
        }

        Object result = joinPoint.proceed();
        timestamps.add(Instant.now());
        return result;
    }
}
