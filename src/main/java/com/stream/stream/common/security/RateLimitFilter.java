package com.stream.stream.common.security;

import com.github.benmanes.caffeine.cache.Cache;
import com.github.benmanes.caffeine.cache.Caffeine;
import com.stream.stream.common.config.RateLimitProperties;
import com.stream.stream.exception.GlobalExceptionHandler;
import com.stream.stream.service.ErrorLogService;
import com.stream.stream.utils.ErrorResponse;
import com.stream.stream.utils.ExceptionCode;
import com.stream.stream.utils.RequestDevice;
import io.github.bucket4j.Bandwidth;
import io.github.bucket4j.Bucket;
import io.github.bucket4j.ConsumptionProbe;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;
import tools.jackson.databind.json.JsonMapper;

import java.io.IOException;
import java.time.Duration;
import java.time.Instant;
import java.util.concurrent.TimeUnit;

import static org.springframework.http.MediaType.APPLICATION_JSON_VALUE;

@Component
@EnableConfigurationProperties(RateLimitProperties.class)
public class RateLimitFilter extends OncePerRequestFilter {

    private final RateLimitProperties properties;
    private final JsonMapper jsonMapper;
    private final ErrorLogService errorLogService;
    private final Cache<String, Bucket> buckets;

    public RateLimitFilter(RateLimitProperties properties, JsonMapper jsonMapper, ErrorLogService errorLogService) {
        this.properties = properties;
        this.jsonMapper = jsonMapper;
        this.errorLogService = errorLogService;
        this.buckets = Caffeine.newBuilder()
                .expireAfterAccess(properties.getExpireMinutes(), TimeUnit.MINUTES)
                .maximumSize(properties.getMaxEntries())
                .build();
    }

    @Override
    protected boolean shouldNotFilter(HttpServletRequest request) {
        if (!properties.isEnabled()) {
            return true;
        }
        String contextPath = request.getContextPath();
        String uri = request.getRequestURI();
        return properties.getPaths().stream().noneMatch(path -> uri.equals(contextPath + path));
    }

    @Override
    protected void doFilterInternal(
            HttpServletRequest request,
            HttpServletResponse response,
            FilterChain filterChain
    ) throws ServletException, IOException {
        String path = request.getRequestURI().substring(request.getContextPath().length());
        String key = path.startsWith("/auth/")
                ? "auth-ip:" + request.getRemoteAddr()
                : resolveClientKey(request);
        Bucket bucket = buckets.get(key, k -> createBucket());

        ConsumptionProbe probe = bucket.tryConsumeAndReturnRemaining(1);
        response.setHeader("X-Rate-Limit-Remaining", String.valueOf(probe.getRemainingTokens()));

        if (probe.isConsumed()) {
            filterChain.doFilter(request, response);
            return;
        }

        long retryAfterSeconds = Math.max(1L, TimeUnit.NANOSECONDS.toSeconds(probe.getNanosToWaitForRefill()));
        response.setStatus(HttpStatus.TOO_MANY_REQUESTS.value());
        response.setHeader("Retry-After", String.valueOf(retryAfterSeconds));
        response.setContentType(APPLICATION_JSON_VALUE);

        String userAgent = request.getHeader("User-Agent");
        RequestDevice device = RequestDevice.fromUserAgent(userAgent);
        ErrorResponse body = ErrorResponse.builder()
                .method(request.getMethod())
                .uri(request.getRequestURI())
                .status(HttpStatus.TOO_MANY_REQUESTS.value())
                .custom_code(ExceptionCode.TOO_MANY_REQUESTS)
                .error(HttpStatus.TOO_MANY_REQUESTS.getReasonPhrase())
                .message("Too many requests. Retry in " + retryAfterSeconds + " seconds.")
                .timestamp(GlobalExceptionHandler.ERROR_TIMESTAMP_FORMAT.format(Instant.now()))
                .field_errors(null)
                .ip(request.getHeader("X-Forwarded-For") != null ? request.getHeader("X-Forwarded-For") : request.getRemoteAddr())
                .user_agent(userAgent)
                .device(device.device())
                .os(device.os())
                .build();
        errorLogService.record(body);
        jsonMapper.writeValue(response.getOutputStream(), body);
    }

    private Bucket createBucket() {
        Bandwidth limit = Bandwidth.builder()
                .capacity(properties.getCapacity())
                .refillGreedy(properties.getRefillTokens(), Duration.ofSeconds(properties.getRefillSeconds()))
                .build();
        return Bucket.builder().addLimit(limit).build();
    }

    private String resolveClientKey(HttpServletRequest request) {
        String apiKey = request.getHeader("X-API-Key");
        if (apiKey != null && !apiKey.isBlank()) {
            return "key:" + apiKey.trim();
        }
        return "ip:" + request.getRemoteAddr();
    }
}