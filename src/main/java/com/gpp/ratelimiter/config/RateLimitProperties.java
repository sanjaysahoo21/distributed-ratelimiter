package com.gpp.ratelimiter.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "app.rate-limit")
public class RateLimitProperties {

    private int defaultRequestsPerMinute = 10;
    private long defaultWindowMillis = 60_000L;

    public int getDefaultRequestsPerMinute() {
        return defaultRequestsPerMinute;
    }

    public void setDefaultRequestsPerMinute(int defaultRequestsPerMinute) {
        this.defaultRequestsPerMinute = defaultRequestsPerMinute;
    }

    public long getDefaultWindowMillis() {
        return defaultWindowMillis;
    }

    public void setDefaultWindowMillis(long defaultWindowMillis) {
        this.defaultWindowMillis = defaultWindowMillis;
    }
}
