package com.stream.stream.security.authorization;

import jakarta.servlet.http.HttpServletRequest;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
import org.springframework.stereotype.Component;

@Component
public class UserExtractor {

    private static final Set<String> ELEVATED_ROLES = Set.of(
            "ADMIN", "USER", "IT"
    );

    private final SuperPermissionExtractor permissionExtractor;

    public UserExtractor(SuperPermissionExtractor permissionExtractor) {
        this.permissionExtractor = Objects.requireNonNull(permissionExtractor);
    }

    public ExtractedUser extract(HttpServletRequest request, String dtoId) {
        Map<String, Object> claims = resolveClaims(request);

        String role = asString(claims.get("role"));
        String requestUserId = firstNonBlank(asString(claims.get("id")), asString(claims.get("sub")));
        String fallbackId = firstNonBlank(asString(dtoId), requestUserId);

        String resolvedId = isElevated(role) ? fallbackId : requestUserId;
        Map<ServicePermissionWRDU, Set<Permission>> permissions = permissionExtractor.extract(claims);

        return new ExtractedUser(role, resolvedId, permissions);
    }

    private boolean isElevated(String role) {
        return role != null && ELEVATED_ROLES.contains(role.trim().toUpperCase());
    }

    private Map<String, Object> resolveClaims(HttpServletRequest request) {
        Map<String, Object> claims = new LinkedHashMap<>();

        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth != null && auth.isAuthenticated()) {
            if (auth instanceof JwtAuthenticationToken jwtAuth) {
                claims.putAll(jwtAuth.getToken().getClaims());
            } else if (auth.getPrincipal() instanceof Jwt jwt) {
                claims.putAll(jwt.getClaims());
            } else if (auth.getDetails() instanceof Map<?, ?> details) {
                putAllStringKeys(claims, details);
            }
        }

        if (request != null) {
            for (String attr : new String[]{"claims", "user"}) {
                Object value = request.getAttribute(attr);
                if (value instanceof Map<?, ?> map) {
                    putAllStringKeys(claims, map);
                }
            }
        }

        return claims;
    }

    private void putAllStringKeys(Map<String, Object> target, Map<?, ?> source) {
        source.forEach((k, v) -> {
            if (k != null) {
                target.putIfAbsent(k.toString(), v);
            }
        });
    }

    private String asString(Object value) {
        if (value == null) {
            return null;
        }
        String s = value.toString().trim();
        return s.isEmpty() ? null : s;
    }

    private String firstNonBlank(String a, String b) {
        return a != null ? a : b;
    }
}