package com.stream.stream.error.service;

import com.stream.stream.error.repository.ErrorLogMyBatis;
import com.stream.stream.error.web.ErrorResponse;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.dao.DataAccessResourceFailureException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
import tools.jackson.databind.json.JsonMapper;

import java.time.Instant;
import java.util.List;
import java.util.Map;

import static org.mockito.Mockito.*;
import static org.assertj.core.api.Assertions.assertThat;

class ErrorLogServiceTest {
    private final ErrorLogMyBatis mapper = mock(ErrorLogMyBatis.class);
    private final ErrorLogService service = new ErrorLogService(mapper, JsonMapper.builder().build());

    @AfterEach
    void clearContext() {
        SecurityContextHolder.clearContext();
    }

    @Test
    void recordsAuthenticatedJwtUserId() {
        setJwt("42");
        when(mapper.findUserName(42L)).thenReturn("Test User");
        ErrorResponse body = ErrorResponse.builder().message("Error").build();
        service.record(body);
        assertThat(body.getName()).isEqualTo("Test User");
        assertThat(body.getUser_id()).isEqualTo(42L);
        verify(mapper).insertErrorLog(body, null, null, "Error", 42L);
    }

    @Test
    void doesNotTrustOtherAuthenticationDetails() {
        var authentication = UsernamePasswordAuthenticationToken.authenticated("user", null, List.of());
        authentication.setDetails(Map.of("id", "42"));
        SecurityContextHolder.getContext().setAuthentication(authentication);
        ErrorResponse body = ErrorResponse.builder().message("Error").build();
        service.record(body);
        assertThat(body.getUser_id()).isNull();
        verify(mapper).insertErrorLog(body, null, null, "Error", null);
        verify(mapper, never()).findUserName(anyLong());
    }

    @Test
    void invalidJwtUserIdDoesNotPreventErrorLogging() {
        setJwt("not-a-number");
        ErrorResponse body = ErrorResponse.builder().message("Error").build();
        service.record(body);
        assertThat(body.getUser_id()).isNull();
        verify(mapper).insertErrorLog(body, null, null, "Error", null);
        verify(mapper, never()).findUserName(anyLong());
    }

    @Test
    void lookupFailureDoesNotPreventErrorLogging() {
        setJwt("42");
        when(mapper.findUserName(42L)).thenThrow(new DataAccessResourceFailureException("database unavailable"));
        ErrorResponse body = ErrorResponse.builder().message("Error").build();
        service.record(body);
        assertThat(body.getName()).isNull();
        assertThat(body.getUser_id()).isEqualTo(42L);
        verify(mapper).insertErrorLog(body, null, null, "Error", 42L);
    }

    private void setJwt(String id) {
        Jwt token = Jwt.withTokenValue("test").header("alg", "HS256")
                .subject("user@example.test").claim("id", id)
                .issuedAt(Instant.now()).expiresAt(Instant.now().plusSeconds(60)).build();
        SecurityContextHolder.getContext().setAuthentication(new JwtAuthenticationToken(token, List.of()));
    }
}
