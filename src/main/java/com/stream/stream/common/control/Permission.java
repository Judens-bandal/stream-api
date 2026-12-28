package com.stream.stream.common.control;

import java.util.EnumSet;
import java.util.Locale;
import java.util.Set;
import lombok.Getter;
import lombok.RequiredArgsConstructor;

@Getter
@RequiredArgsConstructor
public enum Permission {
    WRDU("unli", 15),
    R("read", 1),
    W("write", 2),
    D("delete", 4),
    U("update", 8);

    private final String permission;
    private final int bitmask;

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
        return (toBitmask(granted) & required.bitmask) == required.bitmask;
    }

    public static Set<Permission> fromBitmask(int mask) {
        if (mask < 0 || mask > 15) {
            return Set.of();
        }
        if (mask == 15) {
            return Set.of(WRDU);
        }
        EnumSet<Permission> result = EnumSet.noneOf(Permission.class);
        for (Permission permission : values()) {
            if (permission != WRDU && (mask & permission.bitmask) != 0) {
                result.add(permission);
            }
        }
        return Set.copyOf(result);
    }

    public static int toBitmask(Set<Permission> permissions) {
        int mask = 0;
        if (permissions != null) {
            for (Permission permission : permissions) {
                if (permission != null) {
                    mask |= permission.bitmask;
                }
            }
        }
        return mask;
    }

    public static Set<Permission> parseCompactOrDelimited(String raw) {
        if (raw == null || raw.isBlank()) {
            return Set.of();
        }
        EnumSet<Permission> result = EnumSet.noneOf(Permission.class);
        for (String token : raw.trim().toLowerCase(Locale.ROOT).split("[,\\s]+")) {
            Permission permission = fromValue(token);
            if (permission != null) {
                result.add(permission);
            } else if (token.matches("[rwdu]+")) {
                for (char letter : token.toCharArray()) {
                    result.add(fromValue(String.valueOf(letter)));
                }
            }
        }
        return fromBitmask(toBitmask(result));
    }
}