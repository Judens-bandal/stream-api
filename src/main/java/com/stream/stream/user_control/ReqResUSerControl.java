package com.stream.stream.user_control;

import com.fasterxml.jackson.annotation.JsonPropertyOrder;
import com.stream.stream.error.exception.ExceptionCode;
import jakarta.persistence.Column;
import lombok.Data;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.util.Map;

@Data
public class ReqResUSerControl {

    @Data
    @JsonPropertyOrder({"name", "email", "role", "super_permission"})
    public static class UserRes{
        private String name;
        private String email;
        private String role;
        private String super_permission;
    }

    @Data
    @JsonPropertyOrder({"userId", "name", "method", "uri", "status", "customCode", "error", "message", "timestamp", "fieldErrors", "ip", "userAgent", "device", "os"})
    public static class ErrorRes{
        private Long userId;
        private String name;
        private String method;
        private String uri;

        private int status;

        private ExceptionCode customCode;

        private String error;

        private String message;

        private String timestamp;

        private Map<String, String> fieldErrors;

        private String ip;

        private String userAgent;
        private String device;

        private String os;
    }

}
