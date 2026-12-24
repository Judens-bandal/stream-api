package com.stream.stream.security.authorization;

import java.util.Locale;

import com.stream.stream.user_control.service.UserControlService;
import lombok.Getter;
import lombok.RequiredArgsConstructor;

@Getter
@RequiredArgsConstructor
public enum ServicePermissionWRDU {
    InfoService("InfoService"),
    ErrorLogService("ErrorLogService"),
    UserControlService("UserControlService");

    private final String service;

    public static ServicePermissionWRDU fromValue(String raw) {
        if (raw == null || raw.isBlank()) {
            return null;
        }
        String normalized = raw.trim().toLowerCase(Locale.ROOT);
        for (ServicePermissionWRDU candidate : values()) {
            if (candidate.name().toLowerCase(Locale.ROOT).equals(normalized)
                    || candidate.service.toLowerCase(Locale.ROOT).equals(normalized)) {
                return candidate;
            }
        }
        return null;
    }
}