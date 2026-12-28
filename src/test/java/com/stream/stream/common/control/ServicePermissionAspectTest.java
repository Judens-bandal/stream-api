package com.stream.stream.common.control;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.cache.CacheManager;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.cache.annotation.EnableCaching;
import org.springframework.cache.concurrent.ConcurrentMapCacheManager;
import org.springframework.context.annotation.AnnotationConfigApplicationContext;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.EnableAspectJAutoProxy;
import org.springframework.context.annotation.Import;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.Mockito.*;

class ServicePermissionAspectTest {
    private AnnotationConfigApplicationContext context;
    private ServiceAccessGuard guard;
    private MockHttpServletRequest request;

    @BeforeEach
    void setUp() {
        context = new AnnotationConfigApplicationContext(TestConfig.class);
        guard = context.getBean(ServiceAccessGuard.class);
        request = new MockHttpServletRequest();
        RequestContextHolder.setRequestAttributes(new ServletRequestAttributes(request));
    }

    @AfterEach
    void close() {
        RequestContextHolder.resetRequestAttributes();
        context.close();
    }

    @Test
    void checksPermissionBeforeReturningAnExistingCacheEntry() {
        ProtectedService service = context.getBean(ProtectedService.class);
        assertThat(service.read()).isEqualTo("data");
        assertThat(service.read()).isEqualTo("data");
        verify(guard, times(2)).require(request, null, ServicePermissionWRDU.InfoService, Permission.R);
        verify(context.getBean(Runnable.class), times(1)).run();
        doThrow(new AccessDeniedException("Permission revoked")).when(guard)
                .require(request, null, ServicePermissionWRDU.InfoService, Permission.R);
        assertThatThrownBy(service::read).isInstanceOf(AccessDeniedException.class);
        verify(context.getBean(Runnable.class), times(1)).run();
    }

    @Test
    void methodServiceOverrideUsesErrorLogPermissions() {
        context.getBean(ProtectedService.class).readErrors();
        verify(guard).require(request, null, ServicePermissionWRDU.ErrorLogService, Permission.R);
        verifyNoMoreInteractions(guard);
    }

    @Test
    void forwardsWriteDeleteAndUpdateWithoutExpandingPermissions() {
        ProtectedService service = context.getBean(ProtectedService.class);
        service.write();
        service.delete();
        service.update();
        verify(guard).require(request, null, ServicePermissionWRDU.InfoService, Permission.W);
        verify(guard).require(request, null, ServicePermissionWRDU.InfoService, Permission.D);
        verify(guard).require(request, null, ServicePermissionWRDU.InfoService, Permission.U);
    }

    @Test
    void missingPermissionOrServiceDeclarationCannotExecuteBusinessLogic() {
        assertThatThrownBy(() -> context.getBean(ProtectedService.class).undeclared())
                .isInstanceOf(IllegalStateException.class).hasMessageContaining("Missing service or permission");
        assertThatThrownBy(() -> context.getBean(MissingService.class).read())
                .isInstanceOf(IllegalStateException.class).hasMessageContaining("Missing service or permission");
        verifyNoInteractions(context.getBean(Runnable.class), guard);
    }

    @Configuration
    @EnableAspectJAutoProxy(proxyTargetClass = true)
    @EnableCaching
    @Import(ServicePermissionAspect.class)
    static class TestConfig {
        @Bean
        ServiceAccessGuard accessGuard() {
            return mock(ServiceAccessGuard.class);
        }

        @Bean
        CacheManager cacheManager() {
            return new ConcurrentMapCacheManager("reads");
        }

        @Bean
        Runnable loader() {
            return mock(Runnable.class);
        }

        @Bean
        ProtectedService protectedService(Runnable loader) {
            return new ProtectedService(loader);
        }

        @Bean
        MissingService missingService(Runnable loader) {
            return new MissingService(loader);
        }
    }

    @ServicePermissions(ServicePermissionWRDU.InfoService)
    public static class ProtectedService {
        private final Runnable loader;

        public ProtectedService(Runnable loader) {
            this.loader = loader;
        }

        @RequirePermission(Permission.R)
        @Cacheable(cacheNames = "reads", key = "'all'")
        public String read() {
            loader.run();
            return "data";
        }

        @ServicePermissions(ServicePermissionWRDU.ErrorLogService)
        @RequirePermission(Permission.R)
        public void readErrors() {
            loader.run();
        }

        @RequirePermission(Permission.W)
        public void write() {
            loader.run();
        }

        @RequirePermission(Permission.D)
        public void delete() {
            loader.run();
        }

        @RequirePermission(Permission.U)
        public void update() {
            loader.run();
        }

        public void undeclared() {
            loader.run();
        }
    }

    public static class MissingService {
        private final Runnable loader;

        public MissingService(Runnable loader) {
            this.loader = loader;
        }

        @RequirePermission(Permission.R)
        public void read() {
            loader.run();
        }
    }
}
