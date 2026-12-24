package com.stream.stream.security.authorization;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
import tools.jackson.databind.json.JsonMapper;

import java.time.Instant;
import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class ServiceAccessGuardTest {
    private final ServiceAccessGuard guard = new ServiceAccessGuard(
            new UserExtractor(new SuperPermissionExtractor(JsonMapper.builder().build())));
    private final MockHttpServletRequest request = new MockHttpServletRequest();

    @AfterEach
    void clearContext() {
        SecurityContextHolder.clearContext();
    }

    @Test
    void noServiceEntryReportsMissingService() {
        authenticate(Map.of("UserControlService", List.of("R")));
        assertDenied("No access configured for service InfoService", "reason=missing service");
    }

    @Test
    void serviceWithDifferentPermissionReportsMissingPermission() {
        authenticate(Map.of("InfoService", List.of("W")));
        assertDenied("Permission R is not granted for service InfoService", "reason=missing permission");
    }

    @Test
    void emptyPermissionListReportsMissingPermission() {
        authenticate(Map.of("InfoService", List.of()));
        assertDenied("Permission R is not granted for service InfoService", "reason=missing permission");
    }

    @Test
    void requiredPermissionAndUnlimitedPermissionGrantAccess() {
        authenticate(Map.of("InfoService", List.of("R")));
        assertThat(guard.require(request, null, ServicePermissionWRDU.InfoService, Permission.R).id()).isEqualTo("5");
        authenticate(Map.of("InfoService", List.of("WRDU")));
        assertThat(guard.require(request, null, ServicePermissionWRDU.InfoService, Permission.R).id()).isEqualTo("5");
    }

    private void assertDenied(String clientMessage, String logMessagePart) {
        assertThatThrownBy(() -> guard.require(request, null, ServicePermissionWRDU.InfoService, Permission.R))
                .isInstanceOf(ServiceAccessDeniedException.class)
                .hasMessageContaining(logMessagePart)
                .satisfies(exception -> assertThat(((ServiceAccessDeniedException) exception).getClientMessage())
                        .isEqualTo(clientMessage));
    }

    private void authenticate(Map<String, List<String>> services) {
        Jwt token = Jwt.withTokenValue("test").header("alg", "HS256")
                .subject("test@example.test").claim("id", "5").claim("role", "ADMIN")
                .claim("super_permission", Map.of("service", services))
                .issuedAt(Instant.now()).expiresAt(Instant.now().plusSeconds(60)).build();
        SecurityContextHolder.getContext().setAuthentication(new JwtAuthenticationToken(token, List.of()));
    }
}
