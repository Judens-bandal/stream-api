package com.stream.stream.auth.service;

import com.stream.stream.auth.dto.AuthRequest;
import com.stream.stream.auth.dto.RegisterRequest;
import com.stream.stream.common.control.SuperPermissionExtractor;
import com.stream.stream.security.authentication.TokenConfig;
import com.stream.stream.entity.UserEntity;
import com.stream.stream.auth.repository.UserRepo;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.JwsHeader;
import org.springframework.security.oauth2.jwt.JwtClaimsSet;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.JwtEncoderParameters;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.http.HttpStatus;

import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.Locale;
import java.util.Map;

@Service
public class AuthService {
    private final UserRepo users;
    private final PasswordEncoder passwords;
    private final JwtEncoder tokens;
    private final SuperPermissionExtractor permissions;
    private final String dummyHash;

    public AuthService(UserRepo users, PasswordEncoder passwords, JwtEncoder tokens, SuperPermissionExtractor permissions) {
        this.users = users;
        this.passwords = passwords;
        this.tokens = tokens;
        this.permissions = permissions;
        this.dummyHash = passwords.encode("unmatched-account-password");
    }

    @Transactional
    public void register(RegisterRequest request) {
        validatePasswordBytes(request.password());
        if (request.password().length() < 12) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Password must contain at least 12 characters");
        }
        String email = normalize(request.email());
        if (users.findByEmail(email).isPresent()) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Account already exists");
        }
        users.saveAndFlush(UserEntity.builder().name(request.name().trim()).email(email)
                .passwordHash(passwords.encode(request.password())).role("USER").build());
    }

    @Transactional(readOnly = true)
    public String login(AuthRequest request) {
        validatePasswordBytes(request.password());
        UserEntity user = users.findByEmail(normalize(request.email())).orElse(null);
        boolean matched = passwords.matches(request.password(), user == null ? dummyHash : user.getPasswordHash());
        if (user == null || !matched || !user.isActive()) {
            throw new BadCredentialsException("Invalid email or password");
        }
        Instant now = Instant.now();
        JwtClaimsSet.Builder builder = JwtClaimsSet.builder().issuer(TokenConfig.ISSUER).audience(List.of(TokenConfig.ISSUER))
                .subject(user.getId().toString()).issuedAt(now).expiresAt(now.plus(1, ChronoUnit.HOURS))
                .claim("id", user.getId().toString()).claim("role", user.getRole())
                .claim("roles", List.of(user.getRole()));
        if (user.getSuperPermission() != null) {
            builder.claim("perms", SuperPermissionExtractor.toBitmasks(
                    permissions.extract(Map.of("super_permission", user.getSuperPermission()))));
        }
        JwtClaimsSet claims = builder.build();
        return tokens.encode(JwtEncoderParameters.from(JwsHeader.with(MacAlgorithm.HS256).build(), claims)).getTokenValue();
    }

    private static String normalize(String email) {
        return email.trim().toLowerCase(Locale.ROOT);
    }

    private static void validatePasswordBytes(String password) {
        if (password.getBytes(StandardCharsets.UTF_8).length > 72) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Password must not exceed 72 UTF-8 bytes");
        }
    }
}
