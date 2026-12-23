package com.stream.stream.common.caching;

import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;

import java.time.Duration;

@Data
@Validated
@ConfigurationProperties(prefix = "app.cache", ignoreUnknownFields = true)
public class InfoCacheProperties {
    @NotNull
    private Duration defaultTtl = Duration.ofSeconds(60);
    @Positive
    private long defaultMaxSize = 1000;
    private boolean recordStats = true;

    @AssertTrue(message = "default TTL must be positive")
    public boolean isDefaultTtlPositive() {
        return defaultTtl != null && !defaultTtl.isZero() && !defaultTtl.isNegative();
    }
}
