package com.gpp.ratelimiter.service;

public record RateLimitDecision(
        boolean allowed,
        long limit,
        long remaining,
        long requestCount,
        long resetEpochMillis) {
}
