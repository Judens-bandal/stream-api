package com.stream.stream.security.authorization;

import jakarta.servlet.http.HttpServletRequest;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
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
            ServiceAccessDeniedException denied = new ServiceAccessDeniedException(user, service, required);
            log.warn("{}", denied.getMessage());
            throw denied;
        }

        return user;
    }
}