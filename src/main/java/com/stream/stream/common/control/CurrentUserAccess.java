package com.stream.stream.common.control;

import java.util.List;
import java.util.Map;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.dao.DataAccessException;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Component;

@Slf4j
@Component
@RequiredArgsConstructor
public class CurrentUserAccess {
    private final JdbcTemplate jdbc;
    private final SuperPermissionExtractor permissions;

    public ExtractedUser resolve(ExtractedUser authenticated) {
        long id;
        try {
            id = Long.parseLong(authenticated.id());
        } catch (NumberFormatException ex) {
            throw new AccessDeniedException("Authenticated user ID is missing or invalid", ex);
        }
        try {
            // JDBC avoids stale managed entities and second-level permission caches.
            List<ExtractedUser> users = jdbc.query(
                    "SELECT role, is_active, super_permission FROM users WHERE id = ?",
                    (row, index) -> {
                        if (!row.getBoolean("is_active")) {
                            throw new AccessDeniedException("Account is inactive");
                        }
                        String json = row.getString("super_permission");
                        return new ExtractedUser(row.getString("role"), Long.toString(id),
                                permissions.extract(json == null ? Map.of() : Map.of("super_permission", json)));
                    }, id);
            if (users.size() != 1) {
                throw new AccessDeniedException("Authenticated account does not exist");
            }
            return users.get(0);
        } catch (DataAccessException ex) {
            log.error("Unable to load current authorization for userId={}", id, ex);
            throw new AccessDeniedException("Unable to verify current account permissions", ex);
        }
    }
}
