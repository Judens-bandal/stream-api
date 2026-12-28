package com.stream.stream.security.handler;

import com.stream.stream.error.service.ErrorLogService;
import com.stream.stream.error.web.ErrorResponse;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
import tools.jackson.databind.json.JsonMapper;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.*;

class RestAccessDeniedHandlerTest {
    @Test
    void returnsJson403AndQueuesIndependentAuditSnapshotWithUserId() throws Exception {
        ErrorLogService audit = mock(ErrorLogService.class);
        JsonMapper json = JsonMapper.builder().build();
        Jwt jwt = Jwt.withTokenValue("test").header("alg", "HS256").subject("20").build();
        SecurityContextHolder.getContext().setAuthentication(new JwtAuthenticationToken(jwt, List.of()));
        try {
            MockHttpServletResponse response = new MockHttpServletResponse();
            new RestAccessDeniedHandler(audit, json).handle(new MockHttpServletRequest("GET", "/info"), response,
                    new AccessDeniedException("internal detail"));
            assertThat(response.getStatus()).isEqualTo(403);
            assertThat(json.readTree(response.getContentAsString()).get("message").asString()).isEqualTo("Access denied");
            ArgumentCaptor<ErrorResponse> snapshot = ArgumentCaptor.forClass(ErrorResponse.class);
            verify(audit).recordAsync(snapshot.capture(), eq("Access denied"), eq(20L));
            snapshot.getValue().setMessage("changed by worker");
            assertThat(response.getContentAsString()).doesNotContain("changed by worker");
        } finally {
            SecurityContextHolder.clearContext();
        }
    }
}
