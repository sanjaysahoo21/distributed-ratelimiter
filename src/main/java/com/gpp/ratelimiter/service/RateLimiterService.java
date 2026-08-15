package com.gpp.ratelimiter.service;

import com.gpp.ratelimiter.config.RateLimitProperties;
import com.gpp.ratelimiter.dto.RateLimitStatusResponse;
import org.springframework.data.redis.RedisConnectionFailureException;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.ZSetOperations;
import org.springframework.data.redis.core.script.RedisScript;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.util.List;
import java.util.Objects;
import java.util.Set;

@Service
public class RateLimiterService {

    public static final String CONFIG_HASH_KEY = "rate-limit:configs";
    private static final String REQUEST_KEY_PREFIX = "rate-limit:requests:";

    private final StringRedisTemplate redisTemplate;
    private final RedisScript<Long> rateLimiterScript;
    private final RateLimitProperties properties;

    public RateLimiterService(StringRedisTemplate redisTemplate,
                              RedisScript<Long> rateLimiterScript,
                              RateLimitProperties properties) {
        this.redisTemplate = redisTemplate;
        this.rateLimiterScript = rateLimiterScript;
        this.properties = properties;
    }

    public void configure(String apiKey, int requestsPerMinute) {
        try {
            redisTemplate.opsForHash().put(CONFIG_HASH_KEY, apiKey, String.valueOf(requestsPerMinute));
        } catch (RedisConnectionFailureException ex) {
            throw new RateLimitServiceException("Redis is unavailable while saving rate limit configuration", ex);
        }
    }

    public RateLimitDecision evaluateAndConsume(String apiKey) {
        RateLimitConfig config = readConfiguration(apiKey);
        long now = Instant.now().toEpochMilli();
        String requestKey = requestKey(apiKey);

        try {
            Long allowed = redisTemplate.execute(
                    rateLimiterScript,
                    List.of(),
                    requestKey,
                    String.valueOf(now),
                    String.valueOf(config.windowMillis()),
                    String.valueOf(config.limit())
            );

            if (allowed == null) {
                throw new RateLimitServiceException("Redis script returned no result", null);
            }

            RateLimitStatus status = readStatus(apiKey, config, now);
            return new RateLimitDecision(allowed == 1L, config.limit(), status.remaining(), status.requestCount(), status.resetEpochMillis());
        } catch (RedisConnectionFailureException ex) {
            throw new RateLimitServiceException("Redis is unavailable while evaluating the rate limit", ex);
        }
    }

    public RateLimitStatusResponse getStatus(String apiKey) {
        RateLimitConfig config = readConfiguration(apiKey);
        long now = Instant.now().toEpochMilli();
        RateLimitStatus status = readStatus(apiKey, config, now);
        return new RateLimitStatusResponse(apiKey, config.limit(), status.remaining(), status.requestCount(), Instant.ofEpochMilli(status.resetEpochMillis()), config.windowMillis());
    }

    public void reset(String apiKey) {
        try {
            redisTemplate.delete(requestKey(apiKey));
        } catch (RedisConnectionFailureException ex) {
            throw new RateLimitServiceException("Redis is unavailable while resetting the rate limit", ex);
        }
    }

    private RateLimitConfig readConfiguration(String apiKey) {
        try {
            Object value = redisTemplate.opsForHash().get(CONFIG_HASH_KEY, apiKey);
            if (value == null) {
                return new RateLimitConfig(properties.getDefaultRequestsPerMinute(), properties.getDefaultWindowMillis());
            }
            int limit = Integer.parseInt(Objects.toString(value));
            return new RateLimitConfig(limit, properties.getDefaultWindowMillis());
        } catch (RedisConnectionFailureException ex) {
            throw new RateLimitServiceException("Redis is unavailable while loading rate limit configuration", ex);
        }
    }

    private RateLimitStatus readStatus(String apiKey, RateLimitConfig config, long now) {
        try {
            String key = requestKey(apiKey);
            Long requestCount = redisTemplate.opsForZSet().zCard(key);
            Set<ZSetOperations.TypedTuple<String>> tuples = redisTemplate.opsForZSet().rangeWithScores(key, 0, 0);
            long resetEpochMillis = now;
            if (tuples != null && !tuples.isEmpty()) {
                ZSetOperations.TypedTuple<String> tuple = tuples.iterator().next();
                if (tuple.getScore() != null) {
                    resetEpochMillis = tuple.getScore().longValue() + config.windowMillis();
                }
            }
            long count = requestCount == null ? 0L : requestCount;
            long remaining = Math.max(0L, config.limit() - count);
            return new RateLimitStatus(count, remaining, resetEpochMillis);
        } catch (RedisConnectionFailureException ex) {
            throw new RateLimitServiceException("Redis is unavailable while reading rate limit status", ex);
        }
    }

    private String requestKey(String apiKey) {
        return REQUEST_KEY_PREFIX + apiKey;
    }

    private record RateLimitConfig(long limit, long windowMillis) {
    }

    private record RateLimitStatus(long requestCount, long remaining, long resetEpochMillis) {
    }
}
