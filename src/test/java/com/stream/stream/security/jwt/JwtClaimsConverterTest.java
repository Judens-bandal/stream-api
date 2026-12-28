package com.stream.stream.security.jwt;

import com.stream.stream.common.control.SuperPermissionExtractor;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.oauth2.jwt.Jwt;

import static org.assertj.core.api.Assertions.assertThat;

class JwtClaimsConverterTest {
    @Test
    void writeOnlyMaskDoesNotCreateReadOrUnlimitedAuthorities() {
        Jwt jwt = Jwt.withTokenValue("test").header("alg", "HS256").subject("20")
                .claim("perms", Map.of("InfoService", 2)).build();
        var auth = new JwtClaimsConverter(new SuperPermissionExtractor()).convert(jwt);
        assertThat(auth.getAuthorities()).extracting(GrantedAuthority::getAuthority).containsExactly("InfoService:W");
    }

    @Test
    void retainsRawClaimsAndExpandsPermissionsConsistently() {
        Jwt jwt = Jwt.withTokenValue("test").header("alg", "HS256").subject("20")
                .claim("role", "role_admin").claim("perms", Map.of("InfoService", 3, "UserControlService", 15)).build();
        var auth = new JwtClaimsConverter(new SuperPermissionExtractor()).convert(jwt);
        assertThat(auth.getToken()).isSameAs(jwt);
        assertThat(auth.getAuthorities()).extracting(GrantedAuthority::getAuthority).containsExactlyInAnyOrder(
                "ROLE_ADMIN", "InfoService:R", "InfoService:W", "UserControlService:WRDU",
                "UserControlService:R", "UserControlService:W", "UserControlService:D", "UserControlService:U");
    }
}
