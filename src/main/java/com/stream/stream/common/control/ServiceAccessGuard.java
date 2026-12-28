package com.stream.stream.common.control;

import jakarta.servlet.http.HttpServletRequest;
import java.util.Objects;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

@Slf4j
@Component
@RequiredArgsConstructor
public class ServiceAccessGuard {

    private final UserExtractor userExtractor;
    private final CurrentUserAccess currentUserAccess;

    public ExtractedUser require(
            HttpServletRequest request,
            String dtoId,
            ServicePermissionWRDU service,
            Permission required
    ) {
        Objects.requireNonNull(service, "service");
        Objects.requireNonNull(required, "required");
        ExtractedUser current = currentUserAccess.resolve(userExtractor.extract(request, null));
        int effectiveMask = Permission.toBitmask(current.permissionsByService().get(service));
        boolean allowed = current.can(service, required);
        log.debug("Service authorization userId={} role={} service={} requiredPermission={} effectiveMask={} allowed={}",
                current.id(), current.role(), service.getService(), required.name(), effectiveMask, allowed);

        if (!allowed) {
            ServiceAccessDeniedException denied = new ServiceAccessDeniedException(current, service, required);
            log.warn("{}", denied.getMessage());
            throw denied;
        }

        return new ExtractedUser(current.role(), UserExtractor.resolveId(current.role(), dtoId, current.id()),
                current.permissionsByService());
    }
}