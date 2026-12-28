package com.stream.stream.common.control;

import java.lang.reflect.Array;
import java.math.BigDecimal;
import java.util.Collection;
import java.util.Collections;
import java.util.EnumMap;
import java.util.EnumSet;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Set;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import tools.jackson.core.JacksonException;
import tools.jackson.core.type.TypeReference;
import tools.jackson.databind.json.JsonMapper;

@Slf4j
@Component
public class SuperPermissionExtractor {
    private static final JsonMapper JSON = JsonMapper.builder().build();
    private static final TypeReference<Map<String, Object>> MAP_TYPE = new TypeReference<>() {};

    public Map<ServicePermissionWRDU, Set<Permission>> extract(Map<String, Object> claims) {
        EnumMap<ServicePermissionWRDU, Set<Permission>> result = new EnumMap<>(ServicePermissionWRDU.class);
        if (claims == null) {
            return Collections.unmodifiableMap(result);
        }
        Object node;
        if (claims.containsKey("perms")) {
            node = claims.get("perms");
        } else {
            Map<?, ?> legacy = asMap(claims.get("super_permission"));
            node = legacy.containsKey("service") ? legacy.get("service") : legacy;
        }
        asMap(node).forEach((key, value) -> {
            ServicePermissionWRDU service = key instanceof ServicePermissionWRDU known ? known
                    : key instanceof String name ? ServicePermissionWRDU.fromValue(name) : null;
            if (service != null) {
                EnumSet<Permission> merged = EnumSet.noneOf(Permission.class);
                merged.addAll(result.getOrDefault(service, Set.of()));
                merged.addAll(parse(value));
                result.put(service, Permission.fromBitmask(Permission.toBitmask(merged)));
            }
        });
        return Collections.unmodifiableMap(result);
    }

    public static Map<String, Integer> toBitmasks(Map<ServicePermissionWRDU, Set<Permission>> permissions) {
        Map<String, Integer> result = new LinkedHashMap<>();
        permissions.forEach((service, values) -> result.put(service.getService(), Permission.toBitmask(values)));
        return Collections.unmodifiableMap(result);
    }

    private static Map<?, ?> asMap(Object raw) {
        if (raw instanceof Map<?, ?> map) {
            return map;
        }
        if (raw instanceof String text && !text.isBlank()) {
            try {
                Map<String, Object> parsed = JSON.readValue(text, MAP_TYPE);
                return parsed == null ? Map.of() : parsed;
            } catch (JacksonException | IllegalArgumentException ex) {
                log.debug("Ignoring malformed service permission JSON", ex);
            }
        }
        return Map.of();
    }

    private static Set<Permission> parse(Object raw) {
        EnumSet<Permission> result = EnumSet.noneOf(Permission.class);
        if (raw instanceof Permission permission) {
            result.add(permission);
        } else if (raw instanceof String text) {
            result.addAll(Permission.parseCompactOrDelimited(text));
        } else if (raw instanceof Number number) {
            try {
                result.addAll(Permission.fromBitmask(new BigDecimal(number.toString()).intValueExact()));
            } catch (NumberFormatException | ArithmeticException ex) {
                log.debug("Ignoring invalid permission bitmask");
            }
        } else if (raw instanceof Collection<?> collection) {
            collection.forEach(value -> result.addAll(parse(value)));
        } else if (raw != null && raw.getClass().isArray()) {
            for (int i = 0; i < Array.getLength(raw); i++) {
                result.addAll(parse(Array.get(raw, i)));
            }
        } else if (raw instanceof Map<?, ?> map) {
            map.forEach((key, value) -> {
                if (truthy(value) && key instanceof String text) {
                    result.addAll(Permission.parseCompactOrDelimited(text));
                }
            });
        }
        return Permission.fromBitmask(Permission.toBitmask(result));
    }

    private static boolean truthy(Object value) {
        return Boolean.TRUE.equals(value)
                || value instanceof Number number && Double.isFinite(number.doubleValue()) && number.doubleValue() != 0
                || value instanceof String text && (text.equalsIgnoreCase("true") || text.equals("1"));
    }
}
