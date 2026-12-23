package com.stream.stream.common.control;

import jakarta.servlet.http.HttpServletRequest;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Component;

@Slf4j
@Component
@RequiredArgsConstructor
public class ServiceAccessGuard {

    private final UserExtractor userExtractor;

    public ExtractedUser require(
            HttpServletRequest request,
            String dtoId,
            ServicePermissionWRDU service,
            Permission required
    ) {
        ExtractedUser user = userExtractor.extract(request, dtoId);

        if (!user.can(service, required)) {
            log.warn("Access denied: userId={}, role={}, service={}, required={}",
                    user.id(), user.role(), service, required);
            throw new AccessDeniedException(
                    "Access denied for " + service.getService() + " (" + required.getPermission() + ")"
            );
        }

        return user;
    }
}