package com.stream.stream.utils;

import com.fasterxml.jackson.annotation.JsonPropertyOrder;
import lombok.Builder;
import lombok.Data;

import java.time.Instant;
import java.util.Map;

@Data
@Builder
@JsonPropertyOrder({"method", "uri", "status","custcode", "error", "message", "timestamp", "fieldErrors"})
public class ErrorResponse {
    private String method;
    private String uri;
    private int status;
    private ExceptionCode custcode;
    private String error;
    private String message;
    private String timestamp;
    private Map<String, String> fieldErrors;
}


