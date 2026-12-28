package com.stream.stream.security.ratelimit;

import com.stream.stream.error.service.ErrorLogService;

import com.stream.stream.error.repository.ErrorLogMyBatis;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockFilterChain;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
import tools.jackson.databind.json.JsonMapper;

import java.time.Instant;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

class RateLimitErrorResponseTest {
    private final JsonMapper json = JsonMapper.builder().build();
    private final ErrorLogMyBatis mapper = mock(ErrorLogMyBatis.class);

    @AfterEach
    void clearContext() {
        SecurityContextHolder.clearContext();
    }

    @Test
    void rateLimitedResponseUsesNullForUnknownUser() throws Exception {
        var response = rejectSecondRequest(createFilter());
        var body = json.readTree(response.getContentAsString());
        assertThat(response.getStatus()).isEqualTo(429);
        assertThat(body.get("user_id").isNull()).isTrue();
        assertThat(body.get("name").isNull()).isTrue();
        verify(mapper).insertErrorLog(any(), any(), isNull(), anyString(), isNull());
    }

    @Test
    void rateLimitedResponseUsesAlreadyAuthenticatedUser() throws Exception {
        Jwt token = Jwt.withTokenValue("test").header("alg", "HS256")
                .subject("user@example.test").claim("id", "42")
                .issuedAt(Instant.now()).expiresAt(Instant.now().plusSeconds(60)).build();
        SecurityContextHolder.getContext().setAuthentication(new JwtAuthenticationToken(token, List.of()));
        when(mapper.findUserName(42L)).thenReturn("Test User");
        var response = rejectSecondRequest(createFilter());
        var body = json.readTree(response.getContentAsString());
        assertThat(response.getStatus()).isEqualTo(429);
        assertThat(body.get("user_id").asLong()).isEqualTo(42L);
        assertThat(body.get("name").asString()).isEqualTo("Test User");
        verify(mapper).insertErrorLog(any(), any(), isNull(), anyString(), eq(42L));
    }

    private RateLimitFilter createFilter() {
        RateLimitProperties properties = new RateLimitProperties();
        properties.setPaths(List.of("/info"));
        properties.setCapacity(1);
        properties.setRefillTokens(1);
        properties.setRefillSeconds(60);
        return new RateLimitFilter(properties, json, new ErrorLogService(mapper, json));
    }

    private MockHttpServletResponse rejectSecondRequest(RateLimitFilter filter) throws Exception {
        filter.doFilter(new MockHttpServletRequest("GET", "/info"),
                new MockHttpServletResponse(), new MockFilterChain());
        var response = new MockHttpServletResponse();
        filter.doFilter(new MockHttpServletRequest("GET", "/info"), response, new MockFilterChain());
        return response;
    }
}
