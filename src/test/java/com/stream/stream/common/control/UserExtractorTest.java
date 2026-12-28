package com.stream.stream.common.control;

import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;

import static org.assertj.core.api.Assertions.assertThat;

class UserExtractorTest {
    private final UserExtractor extractor = new UserExtractor(new SuperPermissionExtractor());
    private final MockHttpServletRequest request = new MockHttpServletRequest();

    @AfterEach
    void clearContext() {
        SecurityContextHolder.clearContext();
    }

    @Test
    void adminAndDoctorCanOverrideIdButFallBackToAuthenticatedId() {
        for (String role : List.of("ADMIN", "DOCTOR", "ROLE_ADMIN", "role_doctor")) {
            authenticate(role);
            assertThat(extractor.extract(request, "99").id()).isEqualTo("99");
            assertThat(extractor.extract(request, null).id()).isEqualTo("20");
            assertThat(extractor.extract(request, " ").id()).isEqualTo("20");
        }
    }

    @Test
    void assistantAndOtherRolesCannotOverrideId() {
        for (String role : List.of("ASSISTANT", "ROLE_ASSISTANT", "USER", "IT", "unknown")) {
            authenticate(role);
            assertThat(extractor.extract(request, "99").id()).isEqualTo("20");
        }
    }

    @Test
    void verifiedRequestFallbackCannotSupplementOrOverrideJwtClaims() {
        authenticate("ASSISTANT");
        request.setAttribute("jwtClaimsVerified", true);
        request.setAttribute("claims", Map.of("role", "ADMIN", "id", "99",
                "perms", Map.of("UserControlService", 15)));
        var result = extractor.extract(request, "99");
        assertThat(result.id()).isEqualTo("20");
        assertThat(result.role()).isEqualTo("ASSISTANT");
        assertThat(result.permissionsByService()).containsOnlyKeys(ServicePermissionWRDU.InfoService);
    }

    @Test
    void unverifiedAttributesAreIgnoredAndVerifiedAttributesAreAccepted() {
        request.setAttribute("user", Map.of("role", "DOCTOR", "id", "30", "perms", Map.of("InfoService", 1)));
        assertThat(extractor.extract(request, null).id()).isNull();
        request.setAttribute("jwtClaimsVerified", true);
        assertThat(extractor.extract(request, null).id()).isEqualTo("30");
        assertThat(extractor.extract(request, "40").id()).isEqualTo("40");
    }

    private void authenticate(String role) {
        Jwt jwt = Jwt.withTokenValue("test").header("alg", "HS256").subject("20")
                .claim("role", role).claim("perms", Map.of("InfoService", 3)).build();
        SecurityContextHolder.getContext().setAuthentication(new JwtAuthenticationToken(jwt, List.of()));
    }
}
