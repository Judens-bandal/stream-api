package com.stream.stream.error.web;

import com.stream.stream.error.exception.ExceptionCode;

import com.stream.stream.security.authorization.ServiceAccessDeniedException;
import com.stream.stream.error.service.ErrorLogService;
import com.stream.stream.error.exception.Excep;
import com.stream.stream.error.exception.ResourceNotFoundException;
import com.stream.stream.error.exception.SecOpsViolationException;
import jakarta.servlet.http.HttpServletRequest;
import lombok.extern.slf4j.Slf4j;
import org.apache.coyote.BadRequestException;
import lombok.RequiredArgsConstructor;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.validation.FieldError;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

import java.time.Instant;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.LinkedHashMap;
import java.util.Map;

@Slf4j
@RestControllerAdvice
@RequiredArgsConstructor
public class GlobalExceptionHandler {

    private final ErrorLogService errorLogService;

    public static final DateTimeFormatter ERROR_TIMESTAMP_FORMAT =
            DateTimeFormatter.ofPattern("yyyy:MM:dd HH:mm:ss")
                    .withZone(ZoneId.systemDefault()); // or ZoneOffset.UTC / ZoneId.of("Asia/Manila")

    @ExceptionHandler(BadCredentialsException.class)
    public ResponseEntity<ErrorResponse> handleBadCredentials(BadCredentialsException ex, HttpServletRequest request) {
        return build(HttpStatus.UNAUTHORIZED, ExceptionCode.UNAUTHORIZED, "Invalid email or password", request, null);
    }

    @ExceptionHandler(ResponseStatusException.class)
    public ResponseEntity<ErrorResponse> handleResponseStatus(ResponseStatusException ex, HttpServletRequest request) {
        HttpStatus status = HttpStatus.valueOf(ex.getStatusCode().value());
        ExceptionCode code = status == HttpStatus.CONFLICT ? ExceptionCode.CONFLICT : ExceptionCode.BAD_REQUEST;
        return build(status, code, ex.getReason(), request, null);
    }

    @ExceptionHandler(ResourceNotFoundException.class)
    public ResponseEntity<ErrorResponse> handleNotFound(
            ResourceNotFoundException ex,
            HttpServletRequest request
    ) {
        return build(HttpStatus.NOT_FOUND, ExceptionCode.NOT_FOUND, ex.getMessage(), request, null);
    }

    @ExceptionHandler(SecOpsViolationException.class)
    public ResponseEntity<ErrorResponse> handleSecOpsViolation(
            SecOpsViolationException ex,
            HttpServletRequest request
    ) {
        return build(HttpStatus.FORBIDDEN, ExceptionCode.FORBIDDEN, ex.getMessage(), request, null);
    }

    @ExceptionHandler(AccessDeniedException.class)
    public ResponseEntity<ErrorResponse> handleAccessDenied(
            AccessDeniedException ex,
            HttpServletRequest request
    ) {
        String message = ex instanceof ServiceAccessDeniedException denied
                ? denied.getClientMessage() : "Access denied";
        String logMessage = ex instanceof ServiceAccessDeniedException ? ex.getMessage() : message;
        return build(HttpStatus.FORBIDDEN, ExceptionCode.FORBIDDEN, message, request, null, logMessage);
    }

    @ExceptionHandler(BadRequestException.class)
    public ResponseEntity<ErrorResponse> handleBadRequest(
            BadRequestException ex,
            HttpServletRequest request
    ) {
        return build(HttpStatus.BAD_REQUEST, ExceptionCode.BAD_REQUEST, ex.getMessage(), request, null);
    }

    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<ErrorResponse> handleValidation(
            MethodArgumentNotValidException ex,
            HttpServletRequest request
    ) {
        Map<String, String> fieldErrors = new LinkedHashMap<>();
        for (FieldError err : ex.getBindingResult().getFieldErrors()) {
            fieldErrors.putIfAbsent(err.getField(), err.getDefaultMessage());
        }
        ValidationErrorCode annotation = ex.getParameter().getMethodAnnotation(ValidationErrorCode.class);
        ExceptionCode code = annotation == null ? ExceptionCode.BAD_REQUEST : annotation.value();
        return build(HttpStatus.BAD_REQUEST, code, "Validation failed", request, fieldErrors);
    }

    @ExceptionHandler(HttpMessageNotReadableException.class)
    public ResponseEntity<ErrorResponse> handleUnreadableJson(
            HttpMessageNotReadableException ex,
            HttpServletRequest request
    ) {
        return build(HttpStatus.BAD_REQUEST, ExceptionCode.BAD_REQUEST, "Malformed JSON request body", request, null);
    }

    @ExceptionHandler(DataIntegrityViolationException.class)
    public ResponseEntity<ErrorResponse> handleConflict(
            DataIntegrityViolationException ex,
            HttpServletRequest request
    ) {
        return build(HttpStatus.CONFLICT, ExceptionCode.CONFLICT, "Database constraint violation", request, null);
    }

    @ExceptionHandler(Excep.class)
    public ResponseEntity<ErrorResponse> handleCustomException(
            Excep ex,
            HttpServletRequest request
    ) {
        ExceptionCode code = ex.getCustcode();
        HttpStatus status = switch (code) {
            case BAD_REQUEST -> HttpStatus.BAD_REQUEST;
            case UNAUTHORIZED -> HttpStatus.UNAUTHORIZED;
            case FORBIDDEN -> HttpStatus.FORBIDDEN;
            case NOT_FOUND -> HttpStatus.NOT_FOUND;
            case CONFLICT -> HttpStatus.CONFLICT;
            case TOO_MANY_REQUESTS -> HttpStatus.TOO_MANY_REQUESTS;
            default -> HttpStatus.INTERNAL_SERVER_ERROR;
        };
        if (status.is5xxServerError()) {
            log.error("Custom error {} on {}", code, request.getRequestURI(), ex);
        }
        return build(status, code, ex.getMessage(), request, null);
    }

    @ExceptionHandler(Exception.class)
    public ResponseEntity<ErrorResponse> handleUnexpected(
            Exception ex,
            HttpServletRequest request
    ) {
        log.error("Unhandled error on {}", request.getRequestURI(), ex);
        return build(HttpStatus.INTERNAL_SERVER_ERROR, ExceptionCode.INTERNAL_SERVER_ERROR,
                "Internal server error", request, null);
    }

    private ResponseEntity<ErrorResponse> build(
            HttpStatus status,
            ExceptionCode custom_code,
            String message,
            HttpServletRequest request,
            Map<String, String> fieldErrors
    ) {
        return build(status, custom_code, message, request, fieldErrors, message);
    }

    private ResponseEntity<ErrorResponse> build(
            HttpStatus status,
            ExceptionCode custom_code,
            String message,
            HttpServletRequest request,
            Map<String, String> fieldErrors,
            String logMessage
    ) {
        String userAgent = request.getHeader("User-Agent");
        RequestDevice device = RequestDevice.fromUserAgent(userAgent);
        ErrorResponse body = ErrorResponse.builder()
                .method(request.getMethod())
                .uri(request.getRequestURI())
                .status(status.value())
                .custom_code(custom_code)
                .error(status.getReasonPhrase())
                .message(message)
                .timestamp(ERROR_TIMESTAMP_FORMAT.format(Instant.now()))
                .field_errors(fieldErrors)
                .ip(request.getHeader("X-Forwarded-For") != null ? request.getHeader("X-Forwarded-For") : request.getRemoteAddr())
                .user_agent(userAgent)
                .device(device.device())
                .os(device.os())
                .build();

        errorLogService.record(body, logMessage);
        return ResponseEntity.status(status).body(body);
    }
}