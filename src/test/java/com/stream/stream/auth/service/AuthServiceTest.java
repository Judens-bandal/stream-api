package com.stream.stream.auth.service;

import com.stream.stream.auth.dto.AuthRequest;
import com.stream.stream.auth.repository.UserRepo;
import com.stream.stream.common.control.SuperPermissionExtractor;
import com.stream.stream.entity.UserEntity;
import java.util.Map;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.JwtEncoderParameters;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.Mockito.*;

class AuthServiceTest {
    private final UserRepo users = mock(UserRepo.class);
    private final PasswordEncoder passwords = mock(PasswordEncoder.class);
    private final JwtEncoder tokens = mock(JwtEncoder.class);
    private final AuthService service = new AuthService(users, passwords, tokens, new SuperPermissionExtractor());

    @Test
    void issuesNumericSubjectAndCanonicalPermissionsFromLegacyRow() {
        UserEntity user = UserEntity.builder().id(20L).email("user@example.test").role("DOCTOR")
                .passwordHash("hash").superPermission(Map.of("service", Map.of("InfoService", "rw"))).build();
        when(users.findByEmail(user.getEmail())).thenReturn(Optional.of(user));
        when(passwords.matches("password", "hash")).thenReturn(true);
        when(tokens.encode(any())).thenReturn(Jwt.withTokenValue("signed").header("alg", "HS256").subject("20").build());

        assertThat(service.login(new AuthRequest(user.getEmail(), "password"))).isEqualTo("signed");

        ArgumentCaptor<JwtEncoderParameters> parameters = ArgumentCaptor.forClass(JwtEncoderParameters.class);
        verify(tokens).encode(parameters.capture());
        var claims = parameters.getValue().getClaims();
        assertThat(claims.getSubject()).isEqualTo("20");
        assertThat(claims.getClaims()).containsEntry("perms", Map.of("InfoService", 3));
        assertThat(claims.getClaims()).doesNotContainKey("super_permission");
    }

    @Test
    void inactiveAccountCannotObtainTokenEvenWithCorrectPassword() {
        when(users.findByEmail("user@example.test")).thenReturn(Optional.of(UserEntity.builder()
                .id(20L).passwordHash("hash").active(false).build()));
        when(passwords.matches("password", "hash")).thenReturn(true);
        assertThatThrownBy(() -> service.login(new AuthRequest("user@example.test", "password")))
                .isInstanceOf(BadCredentialsException.class);
        verifyNoInteractions(tokens);
    }
}
