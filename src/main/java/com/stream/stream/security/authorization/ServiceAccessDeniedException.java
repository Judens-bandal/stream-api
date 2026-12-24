package com.stream.stream.security.authorization;

import org.springframework.security.access.AccessDeniedException;

public class ServiceAccessDeniedException extends AccessDeniedException {
    private final String clientMessage;

    public ServiceAccessDeniedException(ExtractedUser user, ServicePermissionWRDU service, Permission required) {
        super("Access denied: userId=" + user.id() + ", role=" + user.role()
                + ", service=" + service.getService() + ", required=" + required.name()
                + ", reason=" + (user.hasService(service) ? "missing permission" : "missing service"));
        this.clientMessage = user.hasService(service)
                ? "Permission " + required.name() + " is not granted for service " + service.getService()
                : "No access configured for service " + service.getService();
    }

    public String getClientMessage() {
        return clientMessage;
    }
}
