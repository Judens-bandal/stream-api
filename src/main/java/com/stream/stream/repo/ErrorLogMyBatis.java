package com.stream.stream.repo;

import com.stream.stream.utils.ErrorResponse;
import org.apache.ibatis.annotations.Insert;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

@Mapper
public interface ErrorLogMyBatis {

    @Insert("""
            INSERT INTO error_log
                (method, uri, status, custom_code, error, message, timestamp,
                 field_errors, ip, user_agent, device, os)
            VALUES
                (#{body.method}, #{body.uri}, #{body.status}, #{customCode,jdbcType=VARCHAR},
                 #{body.error}, #{body.message}, #{body.timestamp}, #{fieldErrors,jdbcType=VARCHAR},
                 #{body.ip}, #{body.user_agent}, #{body.device}, #{body.os})
            """)
    int insertErrorLog(@Param("body") ErrorResponse body,
                       @Param("customCode") String customCode,
                       @Param("fieldErrors") String fieldErrors);
}
