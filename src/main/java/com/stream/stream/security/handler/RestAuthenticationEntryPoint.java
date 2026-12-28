package com.stream.stream.security.handler;

import com.stream.stream.error.service.ErrorLogService;
import com.stream.stream.error.web.ErrorResponse;
import com.stream.stream.error.exception.ExceptionCode;
import com.stream.stream.error.web.GlobalExceptionHandler;
import com.stream.stream.error.web.RequestDevice;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.security.core.AuthenticationException;
import org.springframework.security.web.AuthenticationEntryPoint;
import org.springframework.stereotype.Component;
import tools.jackson.databind.json.JsonMapper;

import java.io.IOException;
import java.time.Instant;

@Component
@RequiredArgsConstructor
public class RestAuthenticationEntryPoint implements AuthenticationEntryPoint {
    private final ErrorLogService errorLogService;
    private final JsonMapper jsonMapper;

    @Override
    public void commence(HttpServletRequest request, HttpServletResponse response,
                         AuthenticationException exception) throws IOException {
        String userAgent = request.getHeader(HttpHeaders.USER_AGENT);
        RequestDevice device = RequestDevice.fromUserAgent(userAgent);
        ErrorResponse body = ErrorResponse.builder()
                .method(request.getMethod())
                .uri(request.getRequestURI())
                .status(HttpStatus.UNAUTHORIZED.value())
                .custom_code(ExceptionCode.UNAUTHORIZED)
                .error(HttpStatus.UNAUTHORIZED.getReasonPhrase())
                .message("Authentication required or invalid token")
                .timestamp(GlobalExceptionHandler.ERROR_TIMESTAMP_FORMAT.format(Instant.now()))
                .ip(request.getRemoteAddr())
                .user_agent(userAgent)
                .device(device.device())
                .os(device.os())
                .build();
        errorLogService.recordAsync(body.toBuilder().build(), body.getMessage(), null);
        response.setStatus(HttpStatus.UNAUTHORIZED.value());
        response.setHeader(HttpHeaders.WWW_AUTHENTICATE, "Bearer");
        response.setContentType(MediaType.APPLICATION_JSON_VALUE);
        jsonMapper.writeValue(response.getOutputStream(), body);
    }
}
