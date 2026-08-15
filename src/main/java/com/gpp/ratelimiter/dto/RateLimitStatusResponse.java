package com.gpp.ratelimiter.dto;

import java.time.Instant;

public record RateLimitStatusResponse(
        String apiKey,
        long limit,
        long remaining,
        long requestCount,
        Instant resetAt,
        long windowSizeMillis) {
}
