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



}
