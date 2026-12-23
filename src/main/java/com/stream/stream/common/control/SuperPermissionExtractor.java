package com.stream.stream.common.control;

import tools.jackson.core.JacksonException;
import tools.jackson.core.type.TypeReference;
import tools.jackson.databind.json.JsonMapper;
import java.util.Collection;
import java.util.Collections;
import java.util.EnumMap;
import java.util.EnumSet;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

@Slf4j
@Component
public class SuperPermissionExtractor {

    private static final String CLAIM_SUPER_PERMISSION = "super_permission";
    private static final String KEY_SERVICE = "service";
    private static final TypeReference<? extends Map<String, Object>> MAP_TYPE = new TypeReference<>() {};


    private final JsonMapper objectMapper;

    public SuperPermissionExtractor(JsonMapper objectMapper) {
        this.objectMapper = Objects.requireNonNull(objectMapper, "objectMapper must not be null");
    }

    public Map<ServicePermissionWRDU, Set<Permission>> extract(Map<String, Object> claimsOrAttributes) {
        if (claimsOrAttributes == null || claimsOrAttributes.isEmpty()) {
            return Map.of();
        }

        Map<String, Object> superMap = toStringObjectMap(claimsOrAttributes.get(CLAIM_SUPER_PERMISSION));
        if (superMap.isEmpty()) {
            return Map.of();
        }

        Object serviceNode = superMap.containsKey(KEY_SERVICE) ? superMap.get(KEY_SERVICE) : superMap;
        Map<String, Object> serviceMap = toStringObjectMap(serviceNode);
        if (serviceMap.isEmpty()) {
            return Map.of();
        }

        Map<ServicePermissionWRDU, EnumSet<Permission>> working = new EnumMap<>(ServicePermissionWRDU.class);

        for (Map.Entry<String, Object> entry : serviceMap.entrySet()) {
            ServicePermissionWRDU service = ServicePermissionWRDU.fromValue(entry.getKey());
            if (service == null) {
                log.debug("Ignoring unknown service in super_permission: {}", entry.getKey());
                continue;
            }

            EnumSet<Permission> parsed = parsePermissions(entry.getValue());
            if (!parsed.isEmpty()) {
                working.computeIfAbsent(service, k -> EnumSet.noneOf(Permission.class)).addAll(parsed);
            }
        }

        Map<ServicePermissionWRDU, Set<Permission>> result = new EnumMap<>(ServicePermissionWRDU.class);
        working.forEach((k, v) -> result.put(k, Collections.unmodifiableSet(v)));
        return Collections.unmodifiableMap(result);
    }

    private Map<String, Object> toStringObjectMap(Object raw) {
        if (raw == null) {
            return Map.of();
        }
        if (raw instanceof Map<?, ?> rawMap) {
            Map<String, Object> out = new LinkedHashMap<>();
            rawMap.forEach((k, v) -> {
                if (k != null) {
                    out.put(k.toString(), v);
                }
            });
            return out;
        }
        if (raw instanceof String str && !str.isBlank()) {
            try {
                return objectMapper.readValue(str, MAP_TYPE);
            } catch (JacksonException ex) {
                log.debug("Unable to parse super_permission JSON string", ex);
                return Map.of();
            }
        }
        try {
            return objectMapper.convertValue(raw, MAP_TYPE);
        } catch (IllegalArgumentException ex) {
            log.debug("Unsupported super_permission node type: {}", raw.getClass().getName());
            return Map.of();
        }
    }

    private EnumSet<Permission> parsePermissions(Object raw) {
        EnumSet<Permission> perms = EnumSet.noneOf(Permission.class);
        if (raw == null) {
            return perms;
        }
        if (raw instanceof Collection<?> col) {
            col.forEach(item -> addPermission(perms, item));
        } else if (raw instanceof Object[] arr) {
            for (Object item : arr) {
                addPermission(perms, item);
            }
        } else if (raw instanceof Map<?, ?> map) {
            map.forEach((k, v) -> {
                if (Boolean.TRUE.equals(v) || v == null) {
                    addPermission(perms, k);
                }
            });
        } else if (raw instanceof String str) {
            for (String token : str.split("[,\\s]+")) {
                addPermission(perms, token);
            }
        }
        return perms;
    }

    private void addPermission(EnumSet<Permission> target, Object token) {
        if (token == null) {
            return;
        }
        Permission perm = Permission.fromValue(token.toString());
        if (perm != null) {
            target.add(perm);
        }
    }
}