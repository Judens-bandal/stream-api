package com.stream.stream.error.service;

import com.stream.stream.error.repository.ErrorLogMyBatis;
import com.stream.stream.error.web.ErrorResponse;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.dao.DataAccessException;
import org.springframework.scheduling.annotation.Async;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
import org.springframework.stereotype.Service;
import tools.jackson.core.JacksonException;
import tools.jackson.databind.json.JsonMapper;

@Slf4j
@Service
@RequiredArgsConstructor
public class ErrorLogService {
    private final ErrorLogMyBatis errorLogMyBatis;
    private final JsonMapper jsonMapper;

    public void record(ErrorResponse body) {
        record(body, body.getMessage());
    }

    public void record(ErrorResponse body, String logMessage) {
        persist(body, logMessage, authenticatedUserId());
    }

    @Async("securityAuditExecutor")
    public void recordAsync(ErrorResponse snapshot, String logMessage, Long userId) {
        persist(snapshot, logMessage, userId);
    }

    private void persist(ErrorResponse body, String logMessage, Long userId) {
        body.setUser_id(userId);
        body.setName(null);
        if (userId != null) {
            try {
                body.setName(errorLogMyBatis.findUserName(userId));
            } catch (DataAccessException ex) {
                log.error("Failed to resolve error log user name for userId={}", userId, ex);
            }
        }
        try {
            String code = body.getCustom_code() == null ? null : jsonMapper.writeValueAsString(body.getCustom_code());
            String fieldErrors = body.getField_errors() == null ? null : jsonMapper.writeValueAsString(body.getField_errors());
            if (errorLogMyBatis.insertErrorLog(body, code, fieldErrors, logMessage, userId) != 1) {
                log.error("Failed to persist error log: no row inserted for {} {}", body.getMethod(), body.getUri());
            }
        } catch (DataAccessException | JacksonException ex) {
            log.error("Failed to persist error log for {} {}", body.getMethod(), body.getUri(), ex);
        }
    }

    public static Long authenticatedUserId() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if (!(authentication instanceof JwtAuthenticationToken jwt) || !jwt.isAuthenticated()) {
            return null;
        }
        Object id = jwt.getToken().getClaim("id");
        if (id == null) {
            id = jwt.getToken().getSubject();
        }
        if (id == null) {
            return null;
        }
        try {
            return Long.valueOf(id.toString());
        } catch (NumberFormatException ex) {
            log.warn("Cannot record error log user ID: JWT id claim is not a valid integer");
            return null;
        }
    }
}
