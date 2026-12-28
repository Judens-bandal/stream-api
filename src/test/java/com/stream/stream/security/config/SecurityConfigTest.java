package com.stream.stream.security.config;

import com.stream.stream.common.control.*;
import com.stream.stream.error.service.ErrorLogService;
import com.stream.stream.error.web.GlobalExceptionHandler;
import com.stream.stream.security.handler.RestAccessDeniedHandler;
import com.stream.stream.security.handler.RestAuthenticationEntryPoint;
import com.stream.stream.security.jwt.JwtClaimsConverter;
import com.stream.stream.info.controller.InfoController;
import com.stream.stream.info.service.InfoService;
import com.stream.stream.info.entity.InfoEntity;
import com.stream.stream.info.repository.InfoMyBatis;
import com.stream.stream.info.repository.InfoRepository;
import com.stream.stream.user_control.controller.UserControlController;
import com.stream.stream.user_control.service.UserControlService;
import com.stream.stream.user_control.repo.UserControlMyBatis;
import com.stream.stream.error.repository.ErrorLogMyBatis;
import java.util.List;
import java.util.Optional;
import java.util.HashMap;
import java.util.Map;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.EnableAspectJAutoProxy;
import org.springframework.context.annotation.Import;
import org.springframework.mock.web.MockServletContext;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.http.MediaType;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.oauth2.jwt.BadJwtException;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.web.FilterChainProxy;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.context.support.AnnotationConfigWebApplicationContext;
import org.springframework.web.servlet.config.annotation.EnableWebMvc;
import tools.jackson.databind.json.JsonMapper;

import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

class SecurityConfigTest {
    private AnnotationConfigWebApplicationContext context;
    private MockMvc mvc;

    @BeforeEach
    void setUp() {
        context = new AnnotationConfigWebApplicationContext();
        context.setServletContext(new MockServletContext());
        context.register(TestConfig.class);
        context.refresh();
        mvc = MockMvcBuilders.webAppContextSetup(context)
                .addFilters(context.getBean(FilterChainProxy.class)).build();
    }

    @AfterEach
    void close() {
        context.close();
    }

    @Test
    void missingAndInvalidTokensReturnJson401AndScheduleAudit() throws Exception {
        for (String token : new String[]{"", "invalid"}) {
            var request = get("/protected");
            if (!token.isEmpty()) {
                request.header("Authorization", "Bearer " + token);
            }
            mvc.perform(request).andExpect(status().isUnauthorized())
                    .andExpect(header().string("WWW-Authenticate", "Bearer"))
                    .andExpect(content().contentType("application/json"))
                    .andExpect(jsonPath("$.status").value(401));
        }
        verify(context.getBean(ErrorLogService.class), times(2)).recordAsync(any(), anyString(), isNull());
    }

    @Test
    void validJwtPermissionsEnforceServiceAndMethodAuthorization() throws Exception {
        mvc.perform(get("/protected").header("Authorization", "Bearer reader")).andExpect(status().isOk());
        mvc.perform(get("/protected").header("Authorization", "Bearer other"))
                .andExpect(status().isForbidden()).andExpect(jsonPath("$.status").value(403));
        mvc.perform(get("/method").header("Authorization", "Bearer reader"))
                .andExpect(status().isForbidden()).andExpect(jsonPath("$.status").value(403));
        mvc.perform(get("/method").header("Authorization", "Bearer admin")).andExpect(status().isOk());
    }

    @Test
    void writeOnlyDatabasePermissionsDenyEveryRealReadEndpointDespiteOldFullAccessToken() throws Exception {
        setMask(2);
        for (String path : new String[]{"/info", "/info/t1", "/info/paged", "/info/bots", "/users", "/users/errors"}) {
            mvc.perform(get(path).header("Authorization", "Bearer full"))
                    .andExpect(status().isForbidden()).andExpect(jsonPath("$.status").value(403));
        }
        verifyNoInteractions(context.getBean(InfoRepository.class), context.getBean(InfoMyBatis.class),
                context.getBean(UserControlMyBatis.class), context.getBean(ErrorLogMyBatis.class));
        mvc.perform(post("/info/create").header("Authorization", "Bearer full").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"Test\",\"department\":\"IT\"}"))
                .andExpect(status().isOk());
    }

    @Test
    void readOnlyDatabasePermissionsAllowReadsAndDenyWritesOnSameToken() throws Exception {
        setMask(1);
        for (String path : new String[]{"/info", "/info/t1", "/info/paged", "/info/bots", "/users", "/users/errors"}) {
            mvc.perform(get(path).header("Authorization", "Bearer full")).andExpect(status().isOk());
        }
        mvc.perform(post("/info/create").header("Authorization", "Bearer full").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"Test\",\"department\":\"IT\"}"))
                .andExpect(status().isForbidden()).andExpect(jsonPath("$.status").value(403));
    }

    @Test
    void databaseRevocationTakesEffectOnNextRequestWithoutNewTokenOrRoleUnion() throws Exception {
        setMask(15);
        mvc.perform(get("/info").header("Authorization", "Bearer full")).andExpect(status().isOk());
        mvc.perform(post("/info/create").header("Authorization", "Bearer full").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"Test\",\"department\":\"IT\"}"))
                .andExpect(status().isOk());
        setMask(2);
        mvc.perform(get("/info").header("Authorization", "Bearer full"))
                .andExpect(status().isForbidden()).andExpect(jsonPath("$.status").value(403));
        setMask(1);
        mvc.perform(get("/info").header("Authorization", "Bearer full")).andExpect(status().isOk());
        mvc.perform(post("/info/create").header("Authorization", "Bearer full").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"Test\",\"department\":\"IT\"}"))
                .andExpect(status().isForbidden());
    }

    @Test
    void errorLogReadRequiresItsOwnServiceEvenIfUserControlIsUnlimited() throws Exception {
        context.getBean(Accounts.class).permissions.put(20L, Map.of("UserControlService", 15, "ErrorLogService", 2));
        mvc.perform(get("/users").header("Authorization", "Bearer full")).andExpect(status().isOk());
        mvc.perform(get("/users/errors").header("Authorization", "Bearer full")).andExpect(status().isForbidden());
        context.getBean(Accounts.class).permissions.put(20L, Map.of("ErrorLogService", 1));
        mvc.perform(get("/users/errors").header("Authorization", "Bearer full")).andExpect(status().isOk());
        mvc.perform(get("/users").header("Authorization", "Bearer full")).andExpect(status().isForbidden());
    }

    private void setMask(int mask) {
        context.getBean(Accounts.class).permissions.put(20L,
                Map.of("InfoService", mask, "UserControlService", mask, "ErrorLogService", mask));
    }

    static class Accounts {
        final Map<Long, Map<String, Integer>> permissions = new HashMap<>(Map.of(
                20L, Map.of("InfoService", 1), 21L, Map.of("UserControlService", 15),
                22L, Map.of("InfoService", 1)));
    }

    @Configuration
    @EnableWebMvc
    @EnableAspectJAutoProxy(proxyTargetClass = true)
    @Import({SecurityConfig.class, SuperPermissionExtractor.class, UserExtractor.class, ServiceAccessGuard.class,
            JwtClaimsConverter.class, RestAuthenticationEntryPoint.class, RestAccessDeniedHandler.class,
            GlobalExceptionHandler.class, ProtectedController.class, CurrentUserAccess.class,
            InfoController.class, InfoService.class, UserControlController.class, UserControlService.class,
            ServicePermissionAspect.class})
    static class TestConfig {
        @Bean
        ErrorLogService errorLogService() {
            return mock(ErrorLogService.class);
        }

        @Bean
        JsonMapper jsonMapper() {
            return JsonMapper.builder().build();
        }

        @Bean
        Accounts accounts() {
            return new Accounts();
        }

        @Bean
        JdbcTemplate jdbcTemplate(Accounts accounts, JsonMapper json) {
            JdbcTemplate jdbc = mock(JdbcTemplate.class);
            when(jdbc.query(anyString(), org.mockito.ArgumentMatchers.<RowMapper<ExtractedUser>>any(), anyLong()))
                    .thenAnswer(invocation -> {
                        Long id = invocation.getArgument(2);
                        java.sql.ResultSet row = mock(java.sql.ResultSet.class);
                        when(row.getBoolean("is_active")).thenReturn(true);
                        when(row.getString("role")).thenReturn(id == 22L ? "ADMIN" : "ASSISTANT");
                        when(row.getString("super_permission")).thenReturn(json.writeValueAsString(accounts.permissions.get(id)));
                        return List.of(invocation.<RowMapper<ExtractedUser>>getArgument(1).mapRow(row, 0));
                    });
            return jdbc;
        }

        @Bean
        InfoRepository infoRepository() {
            return mock(InfoRepository.class);
        }

        @Bean
        InfoMyBatis infoMyBatis() {
            InfoMyBatis mapper = mock(InfoMyBatis.class);
            when(mapper.findById(1)).thenReturn(Optional.of(InfoEntity.builder().id(1).name("Test").build()));
            return mapper;
        }

        @Bean
        UserControlMyBatis userControlMyBatis() {
            return mock(UserControlMyBatis.class);
        }

        @Bean
        ErrorLogMyBatis errorLogMyBatis() {
            return mock(ErrorLogMyBatis.class);
        }

        @Bean
        JwtDecoder jwtDecoder() {
            return token -> {
                if (token.equals("invalid")) {
                    throw new BadJwtException("invalid token");
                }
                String id = token.equals("other") ? "21" : token.equals("admin") ? "22" : "20";
                return Jwt.withTokenValue(token).header("alg", "HS256").subject(id)
                        .claim("role", token.equals("admin") ? "ADMIN" : "ASSISTANT")
                        .claim("perms", token.equals("full") ? Map.of("InfoService", 15, "UserControlService", 15, "ErrorLogService", 15)
                                : token.equals("other") ? Map.of("UserControlService", 15)
                                : Map.of("InfoService", 1)).build();
            };
        }
    }

    @RestController
    public static class ProtectedController {
        private final ServiceAccessGuard guard;

        public ProtectedController(ServiceAccessGuard guard) {
            this.guard = guard;
        }

        @GetMapping("/protected")
        public String protectedService() {
            guard.require(null, null, ServicePermissionWRDU.InfoService, Permission.R);
            return "ok";
        }

        @GetMapping("/method")
        @PreAuthorize("hasRole('ADMIN')")
        public String protectedMethod() {
            return "ok";
        }
    }
}
