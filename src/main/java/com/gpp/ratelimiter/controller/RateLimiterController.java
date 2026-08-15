package com.gpp.ratelimiter.controller;

import com.gpp.ratelimiter.dto.ApiResponse;
import com.gpp.ratelimiter.dto.ConfigureRateLimitRequest;
import com.gpp.ratelimiter.dto.RateLimitStatusResponse;
import com.gpp.ratelimiter.service.RateLimitDecision;
import com.gpp.ratelimiter.service.RateLimiterService;
import jakarta.validation.Valid;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api")
public class RateLimiterController {

    private final RateLimiterService rateLimiterService;

    public RateLimiterController(RateLimiterService rateLimiterService) {
        this.rateLimiterService = rateLimiterService;
    }

    @PostMapping("/data")
    public ResponseEntity<ApiResponse> processData(@RequestHeader("X-API-Key") String apiKey) {
        RateLimitDecision decision = rateLimiterService.evaluateAndConsume(apiKey);
        HttpHeaders headers = buildHeaders(decision);
        if (!decision.allowed()) {
            return ResponseEntity.status(HttpStatus.TOO_MANY_REQUESTS).headers(headers)
                    .body(new ApiResponse("Rate limit exceeded", apiKey));
        }
        return ResponseEntity.ok().headers(headers)
                .body(new ApiResponse("Request processed successfully", apiKey));
    }

    @PostMapping("/rate-limit/configure")
    public ResponseEntity<ApiResponse> configure(@Valid @RequestBody ConfigureRateLimitRequest request) {
        rateLimiterService.configure(request.apiKey(), request.requestsPerMinute());
        return ResponseEntity.ok(new ApiResponse("Rate limit configured", request.apiKey()));
    }

    @GetMapping("/rate-limit/status/{apiKey}")
    public RateLimitStatusResponse status(@PathVariable String apiKey) {
        return rateLimiterService.getStatus(apiKey);
    }

    @DeleteMapping("/rate-limit/reset/{apiKey}")
    public ResponseEntity<ApiResponse> reset(@PathVariable String apiKey) {
        rateLimiterService.reset(apiKey);
        return ResponseEntity.ok(new ApiResponse("Rate limit reset", apiKey));
    }

    private HttpHeaders buildHeaders(RateLimitDecision decision) {
        HttpHeaders headers = new HttpHeaders();
        headers.add("X-RateLimit-Limit", String.valueOf(decision.limit()));
        headers.add("X-RateLimit-Remaining", String.valueOf(decision.remaining()));
        headers.add("X-RateLimit-Reset", String.valueOf(decision.resetEpochMillis() / 1000));
        return headers;
    }
}
