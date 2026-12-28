package com.stream.stream.error.entity;

import com.stream.stream.error.exception.ExceptionCode;
import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.util.Map;


@Data
@Builder
@AllArgsConstructor
@Entity
@Table(name = "error_log")
public class ErrorLogEntity {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "user_id")
    private Long userId;

    @Column(name = "name", length = 150)
    private String name;

    @Column
    private String method;

    @Column
    private String uri;

    @Column
    private int status;

    @Column(name = "custom_code")
    @JdbcTypeCode(SqlTypes.JSON)
    private ExceptionCode customCode;

    @Column
    private String error;

    @Column
    private String message;

    @Column
    private String timestamp;

    @Column(name = "field_errors")
    @JdbcTypeCode(SqlTypes.JSON)
    private Map<String, String> fieldErrors;

    @Column
    private String ip;

    @Column(name = "user_agent")
    private String userAgent;

    @Column
    private String device;

    @Column
    private String os;
}
