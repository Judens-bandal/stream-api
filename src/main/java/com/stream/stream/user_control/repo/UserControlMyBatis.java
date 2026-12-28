package com.stream.stream.user_control.repo;

import com.stream.stream.user_control.ReqResUSerControl;
import jakarta.servlet.http.HttpServletRequest;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Result;
import org.apache.ibatis.annotations.Results;
import org.apache.ibatis.annotations.Select;

import java.util.List;

@Mapper
public interface UserControlMyBatis {

    @Select("SELECT name, email, role, super_permission FROM users")
    @Results({
            @Result(column = "name", property = "name"),
            @Result(column = "email", property = "email"),
            @Result(column = "role", property = "role"),
            @Result(column = "super_permission", property = "super_permission")
    })
    List<ReqResUSerControl.UserRes> getAllUsers();


    //lorem ipsum
//    @Select("SELECT id, error_code, message, timestamp FROM error_logs")
//    @Results({
//            @Result(column = "id", property = "id"),
//            @Result(column = "error_code", property = "error_code"),
//            @Result(column = "message", property = "message"),
//            @Result(column = "timestamp", property = "timestamp")
//    })
//    List<ReqResUSerControl.ErrorLogRes> getAllErrorLogs();

}
