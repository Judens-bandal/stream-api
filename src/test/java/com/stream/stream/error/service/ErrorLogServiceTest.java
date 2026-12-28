package com.stream.stream.error.service;

import com.stream.stream.error.repository.ErrorLogMyBatis;
import com.stream.stream.error.web.ErrorResponse;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.dao.DataAccessResourceFailureException;
import org.springframework.context.annotation.AnnotationConfigApplicationContext;
import com.stream.stream.security.config.SecurityAuditConfig;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicReference;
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

    @Test
    void asyncAuditUsesCapturedIdentityOnWorkerThread() throws Exception {
        CountDownLatch recorded = new CountDownLatch(1);
        AtomicReference<String> threadName = new AtomicReference<>();
        ErrorResponse body = ErrorResponse.builder().message("Denied").build();
        when(mapper.findUserName(42L)).thenReturn("Verified User");
        when(mapper.insertErrorLog(body, null, null, "Denied", 42L)).thenAnswer(invocation -> {
            threadName.set(Thread.currentThread().getName());
            recorded.countDown();
            return 1;
        });
        try (AnnotationConfigApplicationContext context = new AnnotationConfigApplicationContext()) {
            context.register(SecurityAuditConfig.class);
            context.registerBean(ErrorLogMyBatis.class, () -> mapper);
            context.registerBean(JsonMapper.class, () -> JsonMapper.builder().build());
            context.registerBean(ErrorLogService.class);
            context.refresh();
            context.getBean(ErrorLogService.class).recordAsync(body, "Denied", 42L);
            assertThat(recorded.await(5, TimeUnit.SECONDS)).isTrue();
            assertThat(threadName.get()).startsWith("security-audit-");
            assertThat(body.getUser_id()).isEqualTo(42L);
            assertThat(body.getName()).isEqualTo("Verified User");
        }
    }

    private void setJwt(String id) {
        Jwt token = Jwt.withTokenValue("test").header("alg", "HS256")
                .subject("user@example.test").claim("id", id)
                .issuedAt(Instant.now()).expiresAt(Instant.now().plusSeconds(60)).build();
        SecurityContextHolder.getContext().setAuthentication(new JwtAuthenticationToken(token, List.of()));
    }
}
