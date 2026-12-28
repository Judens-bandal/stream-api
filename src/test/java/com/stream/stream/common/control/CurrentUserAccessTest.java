package com.stream.stream.common.control;

import java.util.List;
import java.util.Map;
import java.util.Set;
import org.junit.jupiter.api.Test;
import org.springframework.dao.DataAccessResourceFailureException;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.security.access.AccessDeniedException;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

class CurrentUserAccessTest {
    private final JdbcTemplate jdbc = mock(JdbcTemplate.class);
    private final CurrentUserAccess access = new CurrentUserAccess(jdbc, new SuperPermissionExtractor());
    private final ExtractedUser jwtUser = new ExtractedUser("ADMIN", "20",
            Map.of(ServicePermissionWRDU.InfoService, Set.of(Permission.WRDU)));

    @Test
    void everyResolutionReloadsDatabaseAndDoesNotUnionOldJwtPermissions() throws Exception {
        java.sql.ResultSet row = mock(java.sql.ResultSet.class);
        when(row.getBoolean("is_active")).thenReturn(true);
        when(row.getString("role")).thenReturn("ASSISTANT");
        when(row.getString("super_permission")).thenReturn("{\"InfoService\":2}", "{\"InfoService\":1}");
        when(jdbc.query(anyString(), org.mockito.ArgumentMatchers.<RowMapper<ExtractedUser>>any(), eq(20L)))
                .thenAnswer(invocation -> List.of(invocation.<RowMapper<ExtractedUser>>getArgument(1).mapRow(row, 0)));
        ExtractedUser first = access.resolve(jwtUser);
        assertThat(first.role()).isEqualTo("ASSISTANT");
        assertThat(first.can(ServicePermissionWRDU.InfoService, Permission.R)).isFalse();
        assertThat(first.can(ServicePermissionWRDU.InfoService, Permission.W)).isTrue();
        ExtractedUser second = access.resolve(jwtUser);
        assertThat(second.can(ServicePermissionWRDU.InfoService, Permission.R)).isTrue();
        assertThat(second.can(ServicePermissionWRDU.InfoService, Permission.W)).isFalse();
        verify(jdbc, times(2)).query(anyString(), org.mockito.ArgumentMatchers.<RowMapper<ExtractedUser>>any(), eq(20L));
    }

    @Test
    void missingInactiveAndUnverifiableAccountsFailClosed() throws Exception {
        when(jdbc.query(anyString(), org.mockito.ArgumentMatchers.<RowMapper<ExtractedUser>>any(), eq(20L)))
                .thenReturn(List.of());
        assertThatThrownBy(() -> access.resolve(jwtUser)).isInstanceOf(AccessDeniedException.class);
        java.sql.ResultSet row = mock(java.sql.ResultSet.class);
        when(row.getBoolean("is_active")).thenReturn(false);
        when(jdbc.query(anyString(), org.mockito.ArgumentMatchers.<RowMapper<ExtractedUser>>any(), eq(20L)))
                .thenAnswer(invocation -> List.of(invocation.<RowMapper<ExtractedUser>>getArgument(1).mapRow(row, 0)));
        assertThatThrownBy(() -> access.resolve(jwtUser)).isInstanceOf(AccessDeniedException.class);
        when(jdbc.query(anyString(), org.mockito.ArgumentMatchers.<RowMapper<ExtractedUser>>any(), eq(20L)))
                .thenThrow(new DataAccessResourceFailureException("offline"));
        assertThatThrownBy(() -> access.resolve(jwtUser)).isInstanceOf(AccessDeniedException.class);
        assertThatThrownBy(() -> access.resolve(new ExtractedUser(null, null, Map.of())))
                .isInstanceOf(AccessDeniedException.class);
    }
}
