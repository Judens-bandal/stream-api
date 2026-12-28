package com.stream.stream.user_control.service;

import com.stream.stream.error.exception.Excep;
import com.stream.stream.error.exception.ExceptionCode;
import com.stream.stream.error.repository.ErrorLogMyBatis;
import com.stream.stream.common.control.Permission;
import com.stream.stream.common.control.ServicePermissions;
import com.stream.stream.common.control.RequirePermission;
import com.stream.stream.common.control.ServicePermissionWRDU;
import com.stream.stream.user_control.ReqResUSerControl;
import com.stream.stream.user_control.repo.UserControlMyBatis;
import jakarta.servlet.http.HttpServletRequest;
import lombok.AllArgsConstructor;
import org.springframework.dao.DataAccessException;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
@AllArgsConstructor
@ServicePermissions(ServicePermissionWRDU.UserControlService)
public class UserControlService {
    private final UserControlMyBatis userControlMyBatis;
    private final ErrorLogMyBatis errorLogMyBatis;

    @RequirePermission(Permission.R)
    public List<ReqResUSerControl.UserRes> getAllUsers(HttpServletRequest request) {
        try {
            return userControlMyBatis.getAllUsers();
        } catch (DataAccessException e) {
            throw new Excep(ExceptionCode.USER_FETCH_ERR, e);
        }
    }


//    @ServicePermissions(ServicePermissionWRDU.ErrorLogService)
    @RequirePermission(Permission.R)
    public List<ReqResUSerControl.ErrorRes> getAllErrors(HttpServletRequest request) {
        try {
            return errorLogMyBatis.getAllErrors();
        } catch (DataAccessException e) {
            throw new Excep(ExceptionCode.USER_FETCH_ERR, e);
        }
    }
}
