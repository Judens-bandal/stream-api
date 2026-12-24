package com.stream.stream.info.service;

import com.stream.stream.security.authorization.Permission;
import com.stream.stream.security.authorization.ServiceAccessGuard;
import com.stream.stream.security.authorization.ServicePermissionWRDU;
import com.stream.stream.info.dto.InfoDto;
import com.stream.stream.info.entity.InfoEntity;
import com.stream.stream.info.repository.InfoMyBatis;
import com.stream.stream.info.repository.InfoRepository;
import com.stream.stream.error.exception.ExceptionCode;
import com.stream.stream.error.exception.Excep;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.security.access.AccessDeniedException;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

class InfoServicePermissionTest {

    @Test
    void permittedUserCanCreateInfo() {
        InfoRepository repository = mock(InfoRepository.class);
        ServiceAccessGuard guard = mock(ServiceAccessGuard.class);
        InfoService service = new InfoService(repository, mock(InfoMyBatis.class), guard);
        InfoDto.InfoReq dto = new InfoDto.InfoReq();
        dto.setName("Test");
        dto.setDepartment("IT");
        MockHttpServletRequest request = new MockHttpServletRequest();
        when(repository.save(any())).thenReturn(InfoEntity.builder().id(1).name("Test").department("IT").build());

        var result = service.createInfo(dto, request);

        verify(guard).require(request, null, ServicePermissionWRDU.InfoService, Permission.W);
        assertThat(result.getData().getName()).isEqualTo("Test");
        verify(repository).save(any(InfoEntity.class));
    }

    @Test
    void deniedUserCannotWriteAndReceivesAccessDenied() {
        InfoRepository repository = mock(InfoRepository.class);
        ServiceAccessGuard guard = mock(ServiceAccessGuard.class);
        InfoService service = new InfoService(repository, mock(InfoMyBatis.class), guard);
        MockHttpServletRequest request = new MockHttpServletRequest();
        doThrow(new AccessDeniedException("Denied"))
                .when(guard).require(request, null, ServicePermissionWRDU.InfoService, Permission.W);

        assertThatThrownBy(() -> service.createInfo(new InfoDto.InfoReq(), request))
                .isInstanceOf(AccessDeniedException.class);
        verifyNoInteractions(repository);
    }

    @Test
    void persistenceFailureUsesCreateInfoError() {
        InfoRepository repository = mock(InfoRepository.class);
        InfoService service = new InfoService(repository, mock(InfoMyBatis.class), mock(ServiceAccessGuard.class));
        RuntimeException failure = new RuntimeException("Database failure");
        when(repository.save(any(InfoEntity.class))).thenThrow(failure);

        assertThatThrownBy(() -> service.createInfo(new InfoDto.InfoReq(), new MockHttpServletRequest()))
                .isInstanceOf(Excep.class)
                .hasCause(failure)
                .satisfies(exception -> assertThat(((Excep) exception).getCustcode())
                        .isEqualTo(ExceptionCode.CREATE_INFO_ERR));
    }
}
