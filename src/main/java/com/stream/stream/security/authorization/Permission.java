package com.stream.stream.security.authorization;

import java.util.Locale;
import java.util.Set;
import lombok.Getter;
import lombok.RequiredArgsConstructor;

@Getter
@RequiredArgsConstructor
public enum Permission {
    WRDU("unli"),
    R("read"),
    W("write"),
    D("delete"),
    U("update");

    private final String permission;

    public static Permission fromValue(String raw) {
        if (raw == null || raw.isBlank()) {
            return null;
        }
        return switch (raw.trim().toLowerCase(Locale.ROOT)) {
            case "wrdu", "unli", "*" -> WRDU;
            case "r", "read" -> R;
            case "w", "write" -> W;
            case "d", "delete" -> D;
            case "u", "update" -> U;
            default -> null;
        };
    }

    public static boolean anyImplies(Set<Permission> granted, Permission required) {
        if (granted == null || granted.isEmpty() || required == null) {
            return false;
        }
        return granted.contains(WRDU) || granted.contains(required);
    }
}