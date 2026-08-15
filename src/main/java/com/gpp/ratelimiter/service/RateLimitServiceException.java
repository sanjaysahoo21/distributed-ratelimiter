package com.gpp.ratelimiter.service;

public class RateLimitServiceException extends RuntimeException {

    public RateLimitServiceException(String message, Throwable cause) {
        super(message, cause);
    }
}
