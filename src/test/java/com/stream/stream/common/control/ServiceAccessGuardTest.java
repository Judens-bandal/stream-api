package com.stream.stream.common.control;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;

import java.time.Instant;
import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.*;

class ServiceAccessGuardTest {
    private final CurrentUserAccess currentAccess = mock(CurrentUserAccess.class);
    private final ServiceAccessGuard guard = new ServiceAccessGuard(
            new UserExtractor(new SuperPermissionExtractor()), currentAccess);
    private final MockHttpServletRequest request = new MockHttpServletRequest();

    @BeforeEach
    void useCurrentPermissions() {
        when(currentAccess.resolve(any())).thenAnswer(invocation -> invocation.getArgument(0));
    }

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

    @Test
    void bitmasksNeverGrantOtherOperations() {
        for (int mask : new int[]{1, 2, 15}) {
            Jwt token = Jwt.withTokenValue("test").header("alg", "HS256").subject("5").claim("role", "ADMIN")
                    .claim("perms", Map.of("InfoService", mask)).build();
            SecurityContextHolder.getContext().setAuthentication(new JwtAuthenticationToken(token, List.of()));
            for (Permission operation : new Permission[]{Permission.R, Permission.W, Permission.D, Permission.U}) {
                if ((mask & operation.getBitmask()) == operation.getBitmask()) {
                    assertThat(guard.require(request, null, ServicePermissionWRDU.InfoService, operation).id()).isEqualTo("5");
                } else {
                    assertThatThrownBy(() -> guard.require(request, null, ServicePermissionWRDU.InfoService, operation))
                            .isInstanceOf(ServiceAccessDeniedException.class);
                }
            }
        }
    }

    @Test
    void permissionsBelongToAuthenticatedAccountNotElevatedDtoTarget() {
        ExtractedUser current = new ExtractedUser("ADMIN", "5", Map.of(ServicePermissionWRDU.InfoService, java.util.Set.of(Permission.W)));
        when(currentAccess.resolve(any())).thenReturn(current);
        authenticate(Map.of("InfoService", List.of("WRDU")));
        assertThat(guard.require(request, "99", ServicePermissionWRDU.InfoService, Permission.W).id()).isEqualTo("99");
        assertThatThrownBy(() -> guard.require(request, "99", ServicePermissionWRDU.InfoService, Permission.R))
                .isInstanceOf(ServiceAccessDeniedException.class);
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
