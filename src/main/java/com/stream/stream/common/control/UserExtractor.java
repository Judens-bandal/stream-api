package com.stream.stream.common.control;

import jakarta.servlet.http.HttpServletRequest;
import java.util.LinkedHashMap;
import java.util.Locale;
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
            "ADMIN", "DOCTOR"
    );

    private final SuperPermissionExtractor permissionExtractor;

    public UserExtractor(SuperPermissionExtractor permissionExtractor) {
        this.permissionExtractor = Objects.requireNonNull(permissionExtractor);
    }

    public ExtractedUser extract(HttpServletRequest request, String dtoId) {
        Map<String, Object> claims = resolveClaims(request);

        String role = asString(claims.get("role"));
        String requestUserId = firstNonBlank(asString(claims.get("id")), asString(claims.get("sub")));
        String resolvedId = resolveId(role, dtoId, requestUserId);
        Map<ServicePermissionWRDU, Set<Permission>> permissions = permissionExtractor.extract(claims);

        return new ExtractedUser(role, resolvedId, permissions);
    }

    static String resolveId(String role, String dtoId, String authenticatedId) {
        String requested = dtoId == null || dtoId.isBlank() ? authenticatedId : dtoId.trim();
        return isElevated(role) ? requested : authenticatedId;
    }

    private static boolean isElevated(String role) {
        if (role == null) {
            return false;
        }
        String normalized = role.trim().toUpperCase(Locale.ROOT);
        return ELEVATED_ROLES.contains(normalized.startsWith("ROLE_") ? normalized.substring(5) : normalized);
    }

    private Map<String, Object> resolveClaims(HttpServletRequest request) {
        Map<String, Object> claims = new LinkedHashMap<>();

        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth != null && auth.isAuthenticated()) {
            if (auth instanceof JwtAuthenticationToken jwtAuth) {
                return jwtAuth.getToken().getClaims();
            } else if (auth.getPrincipal() instanceof Jwt jwt) {
                return jwt.getClaims();
            }
        }

        // Only trusted server-side code may mark request claims as verified.
        if (request != null && Boolean.TRUE.equals(request.getAttribute("jwtClaimsVerified"))) {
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