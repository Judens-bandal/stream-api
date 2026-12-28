package com.stream.stream.security.jwt;

import com.stream.stream.common.control.Permission;
import com.stream.stream.common.control.SuperPermissionExtractor;
import java.util.LinkedHashSet;
import java.util.Locale;
import java.util.Set;
import lombok.RequiredArgsConstructor;
import org.springframework.core.convert.converter.Converter;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class JwtClaimsConverter implements Converter<Jwt, JwtAuthenticationToken> {
    private final SuperPermissionExtractor permissions;

    @Override
    public JwtAuthenticationToken convert(Jwt jwt) {
        Set<GrantedAuthority> authorities = new LinkedHashSet<>();
        Object roleClaim = jwt.getClaims().get("role");
        if (roleClaim instanceof String role && !role.isBlank()) {
            String normalized = role.trim().toUpperCase(Locale.ROOT);
            authorities.add(new SimpleGrantedAuthority(normalized.startsWith("ROLE_")
                    ? normalized : "ROLE_" + normalized));
        }
        permissions.extract(jwt.getClaims()).forEach((service, granted) -> {
            for (Permission permission : Permission.values()) {
                if (Permission.anyImplies(granted, permission)) {
                    authorities.add(new SimpleGrantedAuthority(service.getService() + ":" + permission.name()));
                }
            }
        });
        return new JwtAuthenticationToken(jwt, authorities);
    }
}
