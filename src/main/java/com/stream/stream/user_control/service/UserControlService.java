package com.stream.stream.user_control.service;

import com.stream.stream.error.exception.Excep;
import com.stream.stream.error.exception.ExceptionCode;
import com.stream.stream.error.repository.ErrorLogMyBatis;
import com.stream.stream.error.repository.ErrorLogRepo;
import com.stream.stream.security.authorization.Permission;
import com.stream.stream.security.authorization.ServiceAccessGuard;
import com.stream.stream.security.authorization.ServicePermissionWRDU;
import com.stream.stream.user_control.ReqResUSerControl;
import com.stream.stream.user_control.repo.UserControlMyBatis;
import jakarta.servlet.http.HttpServletRequest;
import lombok.AllArgsConstructor;
import org.springframework.dao.DataAccessException;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
@AllArgsConstructor
public class UserControlService {
    private final UserControlMyBatis userControlMyBatis;
    private final ErrorLogMyBatis errorLogMyBatis;
    private final ServiceAccessGuard accessGuard;

    public List<ReqResUSerControl.UserRes> getAllUsers(HttpServletRequest request) {
        accessGuard.require(request, null, ServicePermissionWRDU.UserControlService, Permission.R);
        try {
            return userControlMyBatis.getAllUsers();
        } catch (DataAccessException e) {
            throw new Excep(ExceptionCode.USER_FETCH_ERR, e);
        }
    }


    public List<ReqResUSerControl.ErrorRes> getAllErrors(HttpServletRequest request) {
        accessGuard.require(request, null, ServicePermissionWRDU.UserControlService, Permission.R);

        try {
            return errorLogMyBatis.getAllErrors();
        } catch (DataAccessException e) {
            throw new Excep(ExceptionCode.USER_FETCH_ERR, e);
        }
    }
}
