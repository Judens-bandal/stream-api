package com.stream.stream.error.repository;

import com.stream.stream.auth.entity.UserEntity;
import com.stream.stream.auth.repository.UserRepo;
import com.stream.stream.error.exception.ExceptionCode;
import com.stream.stream.error.service.ErrorLogService;
import com.stream.stream.error.web.ErrorResponse;
import com.stream.stream.security.authorization.Permission;
import com.stream.stream.security.authorization.ServicePermissionWRDU;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.FilterChainProxy;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.context.WebApplicationContext;
import tools.jackson.databind.json.JsonMapper;

import java.util.Map;
import java.util.Set;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@Transactional
@TestPropertySource(properties = {
        "app.security.jwt-secret=AAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAA=",
        "app.rate-limit.enabled=false"
})
class ErrorLogMapperIntegrationTest {
    @Autowired private ErrorLogService errorLogService;
    @Autowired private ErrorLogMyBatis mapper;
    @Autowired private UserRepo users;
    @Autowired private PasswordEncoder passwords;
    @Autowired private WebApplicationContext context;
    @Autowired private FilterChainProxy securityFilterChain;
    @Autowired private JsonMapper json;
    private MockMvc mvc;

    @BeforeEach
    void setUp() {
        mvc = MockMvcBuilders.webAppContextSetup(context).addFilters(securityFilterChain).build();
    }

    @Test
    void readsStoredJsonAndReturnsItThroughErrorsEndpoint() throws Exception {
        String path = "/mapper-test/" + UUID.randomUUID();
        errorLogService.record(ErrorResponse.builder()
                .method("POST").uri(path).status(400).custom_code(ExceptionCode.BAD_REQUEST)
                .error("Bad Request").message("Validation failed").timestamp("2026:12:24 00:00:00")
                .field_errors(Map.of("name", "Name cannot be blank")).build());

        var stored = mapper.getAllErrors().stream().filter(entry -> path.equals(entry.getUri())).findFirst().orElseThrow();
        assertThat(stored.getCustomCode()).isEqualTo(ExceptionCode.BAD_REQUEST);
        assertThat(stored.getFieldErrors()).containsEntry("name", "Name cannot be blank");

        String email = UUID.randomUUID() + "@example.test";
        String password = "a-long-password";
        users.saveAndFlush(UserEntity.builder().name("Error Reader").email(email)
                .passwordHash(passwords.encode(password)).role("USER")
                .superPermission(Map.of("service", Map.of(
                        ServicePermissionWRDU.UserControlService, Set.of(Permission.R)))).build());
        String login = "{\"email\":\"" + email + "\",\"password\":\"" + password + "\"}";
        String token = json.readTree(mvc.perform(post("/auth/login").contentType(MediaType.APPLICATION_JSON)
                        .content(login)).andExpect(status().isOk()).andReturn().getResponse().getContentAsString())
                .get("access_token").asString();
        String response = mvc.perform(get("/users/errors").header(HttpHeaders.AUTHORIZATION, "Bearer " + token))
                .andExpect(status().isOk()).andReturn().getResponse().getContentAsString();
        boolean found = false;
        for (var entry : json.readTree(response).get("data")) {
            if (path.equals(entry.get("uri").asString())) {
                assertThat(entry.get("fieldErrors").get("name").asString()).isEqualTo("Name cannot be blank");
                assertThat(entry.get("customCode").get("code").asInt()).isEqualTo(400);
                found = true;
            }
        }
        assertThat(found).isTrue();
    }
}
