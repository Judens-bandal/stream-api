package com.stream.stream.common.config;

import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;

@Data
@ConfigurationProperties(prefix = "app.rate-limit")
public class RateLimitProperties {
    private boolean enabled = true;
    private long capacity = 60;          // burst size
    private long refillTokens = 60;      // tokens added per period
    private long refillSeconds = 60;     // refill window
    private long expireMinutes = 15;     // evict inactive clients
    private long maxEntries = 50_000;    // cap memory usage
}