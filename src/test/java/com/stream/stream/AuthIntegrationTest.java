package com.stream.stream;

import com.stream.stream.auth.repository.UserRepo;
import com.stream.stream.common.control.Permission;
import com.stream.stream.common.control.ServicePermissionWRDU;
import com.stream.stream.entity.UserEntity;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.oauth2.jwt.JwtException;
import org.springframework.security.web.FilterChainProxy;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.web.context.WebApplicationContext;
import tools.jackson.databind.json.JsonMapper;

import java.util.UUID;
import java.util.Map;
import java.util.Set;
import java.time.Duration;

import static org.awaitility.Awaitility.await;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;

@SpringBootTest
@Transactional
@TestPropertySource(properties = {
        "app.security.jwt-secret=AAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAA=",
        "app.rate-limit.enabled=false"
})
class AuthIntegrationTest {
    @Autowired private WebApplicationContext context;
    @Autowired private FilterChainProxy securityFilterChain;
    @Autowired private UserRepo users;
    @Autowired private PasswordEncoder passwords;
    @Autowired private JsonMapper json;
    @Autowired private JwtDecoder decoder;
    @Autowired private JdbcTemplate jdbc;
    private MockMvc mvc;

    @BeforeEach
    void setUp() {
        mvc = MockMvcBuilders.webAppContextSetup(context).addFilters(securityFilterChain).build();
    }

    @Test
    void registerAndLoginIssueRestrictedToken() throws Exception {
        String email = UUID.randomUUID() + "@example.test";
        String body = "{\"name\":\" Test User \",\"email\":\"" + email + "\",\"password\":\"a-long-password\"}";
        String login = "{\"email\":\"" + email + "\",\"password\":\"a-long-password\"}";
        mvc.perform(post("/auth/register").contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isCreated());

        var stored = users.findByEmail(email).orElseThrow();
        assertThat(stored.getName()).isEqualTo("Test User");
        assertThat(stored.getRole()).isEqualTo("USER");
        assertThat(stored.getPasswordHash()).isNotEqualTo("a-long-password");
        assertThat(passwords.matches("a-long-password", stored.getPasswordHash())).isTrue();
        mvc.perform(post("/auth/register").contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isConflict());
        mvc.perform(post("/auth/login").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"" + email + "\",\"password\":\"wrong-password\"}"))
                .andExpect(status().isUnauthorized());
        var result = mvc.perform(post("/auth/login").contentType(MediaType.APPLICATION_JSON).content(login))
                .andExpect(status().isOk()).andReturn().getResponse();
        assertThat(result.getHeader(HttpHeaders.CACHE_CONTROL)).contains("no-store");
        String token = json.readTree(result.getContentAsString()).get("access_token").asString();
        var decoded = decoder.decode(token);
        assertThat(decoded.getSubject()).isEqualTo(stored.getId().toString());
        assertThat(decoded.getClaimAsStringList("roles")).containsExactly("USER");
        mvc.perform(get("/info").header(HttpHeaders.AUTHORIZATION, "Bearer " + token))
                .andExpect(status().isForbidden());
        assertThatThrownBy(() -> decoder.decode(token + "bad")).isInstanceOf(JwtException.class);
    }

    @Test
    void rejectsShortPasswordsAndUnknownCredentials() throws Exception {
        mvc.perform(post("/auth/register").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"Test\",\"email\":\"short@example.test\",\"password\":\"short\"}"))
                .andExpect(status().isBadRequest());
        mvc.perform(post("/auth/login").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"unknown@example.test\",\"password\":\"wrong-password\"}"))
                .andExpect(status().isUnauthorized());
        mvc.perform(get("/info")).andExpect(status().isUnauthorized());
    }

    @Test
    void registrationRequiresAValidName() throws Exception {
        String email = UUID.randomUUID() + "@example.test";
        String suffix = "\",\"email\":\"" + email + "\",\"password\":\"a-long-password\"}";
        mvc.perform(post("/auth/register").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"" + email + "\",\"password\":\"a-long-password\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.field_errors.name").value("Name cannot be blank"));
        mvc.perform(post("/auth/register").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"   " + suffix))
                .andExpect(status().isBadRequest());
        mvc.perform(post("/auth/register").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"" + "a".repeat(151) + suffix))
                .andExpect(status().isBadRequest());
        assertThat(users.findByEmail(email)).isEmpty();
    }

    @Test
    void createInfoRequiresAdminAndServiceWritePermission() throws Exception {
        String email = UUID.randomUUID() + "@example.test";
        String password = "a-long-password";
        UserEntity admin = users.saveAndFlush(UserEntity.builder()
                .name("Test Admin").email(email).passwordHash(passwords.encode(password)).role("ADMIN").build());
        String login = "{\"email\":\"" + email + "\",\"password\":\"" + password + "\"}";
        String name = UUID.randomUUID().toString();
        String info = "{\"name\":\"" + name + "\",\"department\":\"IT\"}";
        String token = json.readTree(mvc.perform(post("/auth/login").contentType(MediaType.APPLICATION_JSON)
                        .content(login)).andExpect(status().isOk()).andReturn().getResponse().getContentAsString())
                .get("access_token").asString();

        mvc.perform(post("/info/create").header(HttpHeaders.AUTHORIZATION, "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON).content(info))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.status").value(403))
                .andExpect(jsonPath("$.message").value("No access configured for service InfoService"))
                .andExpect(jsonPath("$.user_id").value(admin.getId()))
                .andExpect(jsonPath("$.name").value("Test Admin"));
        assertThat(jdbc.queryForObject("SELECT COUNT(*) FROM infos WHERE name = ?", Integer.class, name)).isZero();
        String deniedWrite = "Access denied: userId=" + admin.getId()
                + ", role=ADMIN, service=InfoService, required=W, reason=missing service";
        assertThat(jdbc.queryForObject("SELECT COUNT(*) FROM error_log WHERE uri = ? AND status = 403 AND message = ? AND user_id = ? AND name = ?",
                Integer.class, "/info/create", deniedWrite, admin.getId(), "Test Admin")).isEqualTo(1);

        for (int i = 0; i < 2; i++) {
            mvc.perform(get("/info").header(HttpHeaders.AUTHORIZATION, "Bearer " + token))
                    .andExpect(status().isForbidden())
                    .andExpect(jsonPath("$.message").value("No access configured for service InfoService"));
        }
        String deniedRead = "Access denied: userId=" + admin.getId()
                + ", role=ADMIN, service=InfoService, required=R, reason=missing service";
        assertThat(jdbc.queryForObject("SELECT COUNT(*) FROM error_log WHERE uri = ? AND status = 403 AND message = ? AND user_id = ? AND name = ?",
                Integer.class, "/info", deniedRead, admin.getId(), "Test Admin")).isEqualTo(2);

        mvc.perform(post("/info/create").header(HttpHeaders.AUTHORIZATION, "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON).content("{\"name\":\"\",\"department\":\"IT\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.name").value("Test Admin"));
        assertThat(jdbc.queryForObject("SELECT COUNT(*) FROM error_log WHERE uri = ? AND status = 400 AND user_id = ? AND name = ?",
                Integer.class, "/info/create", admin.getId(), "Test Admin")).isEqualTo(1);

        admin.setName("Updated Admin");
        users.saveAndFlush(admin);
        mvc.perform(get("/info").header(HttpHeaders.AUTHORIZATION, "Bearer " + token))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.name").value("Updated Admin"));
        assertThat(jdbc.queryForObject("SELECT COUNT(*) FROM error_log WHERE user_id = ? AND message = ? AND name = ?",
                Integer.class, admin.getId(), deniedRead, "Test Admin")).isEqualTo(2);
        assertThat(jdbc.queryForObject("SELECT COUNT(*) FROM error_log WHERE user_id = ? AND message = ? AND name = ?",
                Integer.class, admin.getId(), deniedRead, "Updated Admin")).isEqualTo(1);

        admin.setSuperPermission(Map.of("service", Map.of(ServicePermissionWRDU.InfoService, Set.of())));
        users.saveAndFlush(admin);
        String emptyPermissionsToken = json.readTree(mvc.perform(post("/auth/login").contentType(MediaType.APPLICATION_JSON)
                        .content(login)).andExpect(status().isOk()).andReturn().getResponse().getContentAsString())
                .get("access_token").asString();
        mvc.perform(get("/info").header(HttpHeaders.AUTHORIZATION, "Bearer " + emptyPermissionsToken))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.message").value("Permission R is not granted for service InfoService"));

        admin.setSuperPermission(Map.of("service", Map.of(ServicePermissionWRDU.InfoService, Set.of(Permission.W))));
        users.saveAndFlush(admin);
        String permittedToken = json.readTree(mvc.perform(post("/auth/login").contentType(MediaType.APPLICATION_JSON)
                        .content(login)).andExpect(status().isOk()).andReturn().getResponse().getContentAsString())
                .get("access_token").asString();
        mvc.perform(get("/info").header(HttpHeaders.AUTHORIZATION, "Bearer " + permittedToken))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.message").value("Permission R is not granted for service InfoService"));
        String missingPermission = "Access denied: userId=" + admin.getId()
                + ", role=ADMIN, service=InfoService, required=R, reason=missing permission";
        assertThat(jdbc.queryForObject("SELECT COUNT(*) FROM error_log WHERE user_id = ? AND message = ?",
                Integer.class, admin.getId(), missingPermission)).isEqualTo(2);
        mvc.perform(post("/info/create").header(HttpHeaders.AUTHORIZATION, "Bearer " + permittedToken)
                        .contentType(MediaType.APPLICATION_JSON).content(info))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(0))
                .andExpect(jsonPath("$.data.name").value(name));
        assertThat(jdbc.queryForObject("SELECT COUNT(*) FROM infos WHERE name = ?", Integer.class, name)).isEqualTo(1);
    }

    @Test
    void existingUserWithoutNameCanLogInAndHasNullErrorLogName() throws Exception {
        String email = UUID.randomUUID() + "@example.test";
        String password = "a-long-password";
        UserEntity admin = users.saveAndFlush(UserEntity.builder()
                .email(email).passwordHash(passwords.encode(password)).role("ADMIN").build());
        String login = "{\"email\":\"" + email + "\",\"password\":\"" + password + "\"}";
        String token = json.readTree(mvc.perform(post("/auth/login").contentType(MediaType.APPLICATION_JSON)
                        .content(login)).andExpect(status().isOk()).andReturn().getResponse().getContentAsString())
                .get("access_token").asString();
        var noName = mvc.perform(get("/info").header(HttpHeaders.AUTHORIZATION, "Bearer " + token))
                .andExpect(status().isForbidden()).andReturn().getResponse().getContentAsString();
        assertThat(json.readTree(noName).get("name").isNull()).isTrue();
        assertThat(json.readTree(noName).get("user_id").asLong()).isEqualTo(admin.getId());
        assertThat(jdbc.queryForObject("SELECT COUNT(*) FROM error_log WHERE user_id = ? AND name IS NULL",
                Integer.class, admin.getId())).isEqualTo(1);
    }

    @Test
    void userControlRequiresReadPermissionAndReturnsJsonForNullablePermissions() throws Exception {
        String email = UUID.randomUUID() + "@example.test";
        String password = "a-long-password";
        UserEntity reader = users.saveAndFlush(UserEntity.builder().name("User Reader")
                .email(email).passwordHash(passwords.encode(password)).role("USER").build());
        String otherEmail = UUID.randomUUID() + "@example.test";
        users.saveAndFlush(UserEntity.builder().name("No Permission").email(otherEmail)
                .passwordHash(passwords.encode(password)).role("USER").build());
        String login = "{\"email\":\"" + email + "\",\"password\":\"" + password + "\"}";
        String token = json.readTree(mvc.perform(post("/auth/login").contentType(MediaType.APPLICATION_JSON)
                        .content(login)).andExpect(status().isOk()).andReturn().getResponse().getContentAsString())
                .get("access_token").asString();
        mvc.perform(get("/users").header(HttpHeaders.AUTHORIZATION, "Bearer " + token))
                .andExpect(status().isForbidden());

        reader.setSuperPermission(Map.of("service", Map.of(
                ServicePermissionWRDU.InfoService, Set.of(Permission.W),
                ServicePermissionWRDU.UserControlService, Set.of(Permission.R))));
        users.saveAndFlush(reader);
        String permittedToken = json.readTree(mvc.perform(post("/auth/login").contentType(MediaType.APPLICATION_JSON)
                        .content(login)).andExpect(status().isOk()).andReturn().getResponse().getContentAsString())
                .get("access_token").asString();
        String result = mvc.perform(get("/users").header(HttpHeaders.AUTHORIZATION, "Bearer " + permittedToken))
                .andExpect(status().isOk()).andReturn().getResponse().getContentAsString();
        var data = json.readTree(result).get("data");
        boolean foundReader = false;
        boolean foundOther = false;
        for (var user : data) {
            assertThat(user.has("passwordHash")).isFalse();
            assertThat(user.has("password_hash")).isFalse();
            if (email.equals(user.get("email").asString())) {
                var permissions = json.readTree(user.get("super_permission").asString());
                assertThat(permissions.get("InfoService").asInt()).isEqualTo(2);
                assertThat(permissions.get("UserControlService").asInt()).isEqualTo(1);
                foundReader = true;
            } else if (otherEmail.equals(user.get("email").asString())) {
                assertThat(user.get("super_permission").isNull()).isTrue();
                foundOther = true;
            }
        }
        assertThat(foundReader).isTrue();
        assertThat(foundOther).isTrue();
        mvc.perform(get("/users")).andExpect(status().isUnauthorized());
    }

    @Test
    @Transactional(propagation = Propagation.NOT_SUPPORTED)
    void missingAndInvalidBearerTokensAreSavedAsUnauthorizedErrors() throws Exception {
        String path = "/unauthorized-test/" + UUID.randomUUID();
        var anonymousResponse = mvc.perform(get(path).header(HttpHeaders.USER_AGENT, "test-client"))
                .andExpect(status().isUnauthorized())
                .andExpect(header().string(HttpHeaders.WWW_AUTHENTICATE, "Bearer"))
                .andExpect(jsonPath("$.status").value(401))
                .andExpect(jsonPath("$.custom_code.code").value(401))
                .andReturn().getResponse().getContentAsString();
        assertThat(json.readTree(anonymousResponse).get("name").isNull()).isTrue();
        assertThat(json.readTree(anonymousResponse).get("user_id").isNull()).isTrue();
        mvc.perform(get(path).header(HttpHeaders.AUTHORIZATION, "Bearer invalid-token"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.status").value(401));

        try {
            await().atMost(Duration.ofSeconds(10)).untilAsserted(() ->
                    assertThat(jdbc.queryForObject("SELECT COUNT(*) FROM error_log WHERE uri = ? AND status = 401 AND user_id IS NULL AND name IS NULL",
                            Integer.class, path)).isEqualTo(2));
        } finally {
            jdbc.update("DELETE FROM error_log WHERE uri = ?", path);
        }
    }
}
