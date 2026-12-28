package com.stream.stream.common.control;

import java.util.List;
import java.util.Map;
import java.util.Set;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.security.access.AccessDeniedException;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.Mockito.*;

class SuperPermissionExtractorTest {
    private final SuperPermissionExtractor extractor = new SuperPermissionExtractor();

    @Test
    void decodesCanonicalBitmasksAndCompactStrings() {
        assertPermissions(1, Permission.R);
        assertPermissions(2, Permission.W);
        assertPermissions(3, Permission.R, Permission.W);
        assertPermissions(15, Permission.WRDU);
        assertPermissions("rw", Permission.R, Permission.W);
        assertPermissions("wrdu", Permission.WRDU);
        assertPermissions("*", Permission.WRDU);
        assertPermissions("read, write", Permission.R, Permission.W);
    }

    @Test
    void acceptsLegacyNestedOrFlatPermissionsAndJsonStrings() {
        for (Object legacy : List.of(Map.of("service", Map.of("InfoService", "rw")),
                Map.of("InfoService", "rw"), "{\"service\":{\"InfoService\":\"rw\"}}")) {
            assertThat(extractor.extract(Map.of("super_permission", legacy)).get(ServicePermissionWRDU.InfoService))
                    .containsExactlyInAnyOrder(Permission.R, Permission.W);
        }
    }

    @Test
    void primaryClaimDoesNotMergeOrFallBackToLegacyPrivileges() {
        var claims = Map.<String, Object>of("perms", Map.of("InfoService", 1),
                "super_permission", Map.of("InfoService", 15, "UserControlService", 15));
        var permissions = extractor.extract(claims);
        assertThat(permissions).containsOnlyKeys(ServicePermissionWRDU.InfoService);
        assertThat(permissions.get(ServicePermissionWRDU.InfoService)).containsExactly(Permission.R);
        assertThat(extractor.extract(Map.of("perms", "bad", "super_permission", Map.of("InfoService", 15)))).isEmpty();
    }

    @Test
    void supportsCollectionsPrimitiveArraysAndTruthyMaps() {
        assertPermissions(List.of("read", "w"), Permission.R, Permission.W);
        assertPermissions(new String[]{"r", "write"}, Permission.R, Permission.W);
        assertPermissions(new int[]{1, 2}, Permission.R, Permission.W);
        assertPermissions(Map.of("read", true, "w", 1, "delete", false, "update", "true"),
                Permission.R, Permission.W, Permission.U);
        assertPermissions(Map.of("r", false, "w", 0, "d", "false"));
    }

    @Test
    void malformedAndUnknownInputsCannotGrantPermissions() {
        assertThat(extractor.extract(null)).isEmpty();
        assertThat(extractor.extract(Map.of())).isEmpty();
        assertThat(extractor.extract(Map.of("perms", "{broken"))).isEmpty();
        assertThat(extractor.extract(Map.of("perms", Map.of("UnknownService", 15)))).isEmpty();
        for (Object invalid : List.of(-1, 16, 1.5, Double.NaN, 4294967297L, true, "bad", new Object())) {
            assertPermissions(invalid);
        }
        assertThat(extractor.extract(Map.of("perms", Map.of("infoservice", 1))))
                .containsKey(ServicePermissionWRDU.InfoService);
    }

    @Test
    void resultsAndNestedSetsAreImmutable() {
        var result = extractor.extract(Map.of("perms", Map.of("InfoService", 3)));
        assertThatThrownBy(() -> result.clear()).isInstanceOf(UnsupportedOperationException.class);
        assertThatThrownBy(() -> result.get(ServicePermissionWRDU.InfoService).add(Permission.D))
                .isInstanceOf(UnsupportedOperationException.class);
    }

    @Test
    void unlimitedPermissionOnAnotherServiceDoesNotGrantMissingService() {
        MockHttpServletRequest request = new MockHttpServletRequest();
        request.setAttribute("jwtClaimsVerified", true);
        request.setAttribute("claims", Map.of("sub", "20", "perms", Map.of("UserControlService", 15)));
        CurrentUserAccess current = mock(CurrentUserAccess.class);
        when(current.resolve(any())).thenAnswer(invocation -> invocation.getArgument(0));
        ServiceAccessGuard guard = new ServiceAccessGuard(new UserExtractor(extractor), current);
        assertThatThrownBy(() -> guard.require(request, null, ServicePermissionWRDU.InfoService, Permission.R))
                .isInstanceOf(AccessDeniedException.class).hasMessageContaining("missing service");
    }

    private void assertPermissions(Object raw, Permission... expected) {
        Set<Permission> parsed = extractor.extract(Map.of("perms", Map.of("InfoService", raw)))
                .get(ServicePermissionWRDU.InfoService);
        assertThat(parsed).containsExactlyInAnyOrder(expected);
    }
}
