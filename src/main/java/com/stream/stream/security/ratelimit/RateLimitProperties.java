package com.stream.stream.security.ratelimit;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.Pattern;
import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;

import java.util.List;

@Data
@Validated
@ConfigurationProperties(prefix = "app.rate-limit")
public class RateLimitProperties {
    private boolean enabled = true;
    @NotEmpty
    private List<@NotBlank @Pattern(regexp = "^/[^?#\\s]*$", message = "must be an absolute path without a query string") String> paths =
            List.of("/info/create");
    private long capacity = 60;          // burst size
    private long refillTokens = 60;      // tokens added per period
    private long refillSeconds = 60;     // refill window
    private long expireMinutes = 15;     // evict inactive clients
    private long maxEntries = 50_000;    // cap memory usage
}