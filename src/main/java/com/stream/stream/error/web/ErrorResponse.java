package com.stream.stream.error.web;

import com.stream.stream.error.exception.ExceptionCode;

import com.fasterxml.jackson.annotation.JsonPropertyOrder;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;

import java.util.Map;

@Data
@Builder(toBuilder = true)
@AllArgsConstructor
@JsonPropertyOrder({"method", "uri", "status","custom_code", "error", "message", "user_id", "name", "timestamp", "field_errors", "ip", "user_agent", "device", "os"})
public class ErrorResponse {
    private String method;
    private String uri;
    private int status;
    private ExceptionCode custom_code;
    private String error;
    private String message;
    private Long user_id;
    private String name;
    private String timestamp;
    private Map<String, String> field_errors;
    private String ip;
    private String user_agent;
    private String device;
    private String os;
}
