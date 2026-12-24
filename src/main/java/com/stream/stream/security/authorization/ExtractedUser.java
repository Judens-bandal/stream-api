package com.stream.stream.security.authorization;

import java.util.Collections;
import java.util.EnumMap;
import java.util.EnumSet;
import java.util.Map;
import java.util.Set;

public record ExtractedUser(
        String role,
        String id,
        Map<ServicePermissionWRDU, Set<Permission>> permissionsByService
) {
    public ExtractedUser {
        Map<ServicePermissionWRDU, Set<Permission>> copy = new EnumMap<>(ServicePermissionWRDU.class);
        if (permissionsByService != null) {
            permissionsByService.forEach((svc, perms) -> {
                if (svc != null && perms != null) {
                    EnumSet<Permission> permissions = perms.isEmpty()
                            ? EnumSet.noneOf(Permission.class) : EnumSet.copyOf(perms);
                    copy.put(svc, Collections.unmodifiableSet(permissions));
                }
            });
        }
        permissionsByService = Collections.unmodifiableMap(copy);
    }

    public boolean hasService(ServicePermissionWRDU service) {
        return service != null && permissionsByService.containsKey(service);
    }

    public boolean can(ServicePermissionWRDU service, Permission required) {
        return hasService(service) && Permission.anyImplies(permissionsByService.get(service), required);
    }
}