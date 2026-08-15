package com.gpp.ratelimiter.service;

import com.gpp.ratelimiter.dto.ApiResponse;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

@RestControllerAdvice
public class RateLimitExceptionHandler {

    @ExceptionHandler(RateLimitServiceException.class)
    public ResponseEntity<ApiResponse> handleRateLimitServiceException(RateLimitServiceException exception) {
        return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                .body(new ApiResponse(exception.getMessage(), null));
    }
}
