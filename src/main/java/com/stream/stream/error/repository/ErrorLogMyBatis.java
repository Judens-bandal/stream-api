package com.stream.stream.error.repository;

import com.stream.stream.error.web.ErrorResponse;
import org.apache.ibatis.annotations.Insert;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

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
}
