package com.stream.stream.error.repository;

import com.stream.stream.error.web.ErrorResponse;
import com.stream.stream.user_control.ReqResUSerControl;
import org.apache.ibatis.annotations.*;

import java.util.List;

@Mapper
public interface ErrorLogMyBatis {

    @Select("SELECT name FROM users WHERE id = #{userId}")
    String findUserName(@Param("userId") Long userId);

    @Insert("""
            INSERT INTO error_log
                (user_id, name, method, uri, status, custom_code, error, message, timestamp,
                 field_errors, ip, user_agent, device, os)
            VALUES
                (#{userId,jdbcType=BIGINT}, #{body.name,jdbcType=VARCHAR},
                 #{body.method}, #{body.uri}, #{body.status}, #{customCode,jdbcType=VARCHAR},
                 #{body.error}, #{message,jdbcType=VARCHAR}, #{body.timestamp}, #{fieldErrors,jdbcType=VARCHAR},
                 #{body.ip}, #{body.user_agent}, #{body.device}, #{body.os})
            """)
    int insertErrorLog(@Param("body") ErrorResponse body,
                       @Param("customCode") String customCode,
                       @Param("fieldErrors") String fieldErrors,
                       @Param("message") String message,
                       @Param("userId") Long userId);




    @Select("""
            SELECT
             user_id,
             name,
             method,
             uri,
             status,
             custom_code,
             error,
             message,
             timestamp,
             field_errors,
             ip,
             user_agent,
             device,
             os
            FROM error_log
            """)
    @Results({
            @Result(column = "user_id", property = "userId"),
            @Result(column = "name", property = "name"),
            @Result(column = "method", property = "method"),
            @Result(column = "uri", property = "uri"),
            @Result(column = "status", property = "status"),
            @Result(column = "custom_code", property = "customCode", typeHandler = ExceptionCodeJsonTypeHandler.class),
            @Result(column = "error", property = "error"),
            @Result(column = "message", property = "message"),
            @Result(column = "timestamp", property = "timestamp"),
            @Result(column = "field_errors", property = "fieldErrors", typeHandler = FieldErrorsJsonTypeHandler.class),
            @Result(column = "ip", property = "ip"),
            @Result(column = "user_agent", property = "userAgent"),
            @Result(column = "device", property = "device"),
            @Result(column = "os", property = "os")
    })
    List<ReqResUSerControl.ErrorRes> getAllErrors();
}
