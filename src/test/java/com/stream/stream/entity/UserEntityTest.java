package com.stream.stream.entity;

import java.util.Map;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class UserEntityTest {
    @Test
    void normalizesLegacyPermissionsOnEntityWrites() {
        UserEntity user = UserEntity.builder().superPermission(Map.of("service",
                Map.of("InfoService", "rw", "UserControlService", "wrdu", "UnknownService", 15))).build();
        user.canonicalizePermissions();
        assertThat(user.getSuperPermission()).isEqualTo(Map.of("InfoService", 3, "UserControlService", 15));
        user.canonicalizePermissions();
        assertThat(user.getSuperPermission()).isEqualTo(Map.of("InfoService", 3, "UserControlService", 15));
    }
}
