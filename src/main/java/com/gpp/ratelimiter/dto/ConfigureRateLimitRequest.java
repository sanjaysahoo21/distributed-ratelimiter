package com.gpp.ratelimiter.dto;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;

public record ConfigureRateLimitRequest(
        @NotBlank(message = "apiKey is required") String apiKey,
        @Min(value = 1, message = "requestsPerMinute must be at least 1") int requestsPerMinute) {
}
