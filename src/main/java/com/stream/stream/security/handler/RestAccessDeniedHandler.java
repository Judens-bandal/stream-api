package com.stream.stream.security.handler;

import com.stream.stream.error.exception.ExceptionCode;
import com.stream.stream.error.service.ErrorLogService;
import com.stream.stream.error.web.ErrorResponse;
import com.stream.stream.error.web.GlobalExceptionHandler;
import com.stream.stream.error.web.RequestDevice;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.time.Instant;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.web.access.AccessDeniedHandler;
import org.springframework.stereotype.Component;
import tools.jackson.databind.json.JsonMapper;

@Component
@RequiredArgsConstructor
public class RestAccessDeniedHandler implements AccessDeniedHandler {
    private final ErrorLogService errorLogService;
    private final JsonMapper jsonMapper;

    @Override
    public void handle(HttpServletRequest request, HttpServletResponse response,
                       AccessDeniedException exception) throws IOException {
        String userAgent = request.getHeader(HttpHeaders.USER_AGENT);
        RequestDevice device = RequestDevice.fromUserAgent(userAgent);
        Long userId = ErrorLogService.authenticatedUserId();
        ErrorResponse body = ErrorResponse.builder()
                .method(request.getMethod()).uri(request.getRequestURI())
                .status(HttpStatus.FORBIDDEN.value()).custom_code(ExceptionCode.FORBIDDEN)
                .error(HttpStatus.FORBIDDEN.getReasonPhrase()).message("Access denied")
                .timestamp(GlobalExceptionHandler.ERROR_TIMESTAMP_FORMAT.format(Instant.now()))
                .ip(request.getRemoteAddr()).user_agent(userAgent).user_id(userId)
                .device(device.device()).os(device.os()).build();
        errorLogService.recordAsync(body.toBuilder().build(), body.getMessage(), userId);
        response.setStatus(HttpStatus.FORBIDDEN.value());
        response.setContentType(MediaType.APPLICATION_JSON_VALUE);
        jsonMapper.writeValue(response.getOutputStream(), body);
    }
}
