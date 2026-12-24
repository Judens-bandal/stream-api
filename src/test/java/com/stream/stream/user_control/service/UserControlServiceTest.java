package com.stream.stream.user_control.service;

import com.stream.stream.error.exception.Excep;
import com.stream.stream.error.exception.ExceptionCode;
import com.stream.stream.security.authorization.Permission;
import com.stream.stream.security.authorization.ServiceAccessGuard;
import com.stream.stream.security.authorization.ServicePermissionWRDU;
import com.stream.stream.user_control.ReqResUSerControl;
import com.stream.stream.user_control.repo.UserControlMyBatis;
import org.junit.jupiter.api.Test;
import org.springframework.dao.DataAccessResourceFailureException;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.security.access.AccessDeniedException;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.*;

class UserControlServiceTest {
    private final UserControlMyBatis mapper = mock(UserControlMyBatis.class);
    private final ServiceAccessGuard guard = mock(ServiceAccessGuard.class);
    private final UserControlService service = new UserControlService(mapper, guard);
    private final MockHttpServletRequest request = new MockHttpServletRequest();

    @Test
    void permittedReadReturnsUsersIncludingNullPermissions() {
        var user = new ReqResUSerControl.UserRes();
        user.setName("Test");
        when(mapper.getAllUsers()).thenReturn(List.of(user));

        assertThat(service.getAllUsers(request)).containsExactly(user);
        assertThat(user.getSuper_permission()).isNull();
        verify(guard).require(request, null, ServicePermissionWRDU.UserControlService, Permission.R);
    }

    @Test
    void deniedReadDoesNotQueryDatabase() {
        doThrow(new AccessDeniedException("Denied"))
                .when(guard).require(request, null, ServicePermissionWRDU.UserControlService, Permission.R);
        assertThatThrownBy(() -> service.getAllUsers(request)).isInstanceOf(AccessDeniedException.class);
        verifyNoInteractions(mapper);
    }

    @Test
    void databaseFailureRetainsUserFetchError() {
        var failure = new DataAccessResourceFailureException("database failure");
        when(mapper.getAllUsers()).thenThrow(failure);
        assertThatThrownBy(() -> service.getAllUsers(request)).isInstanceOf(Excep.class)
                .hasCause(failure)
                .satisfies(exception -> assertThat(((Excep) exception).getCustcode())
                        .isEqualTo(ExceptionCode.USER_FETCH_ERR));
    }
}
