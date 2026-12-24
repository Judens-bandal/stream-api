package com.stream.stream.user_control.controller;

import com.stream.stream.shared.response.MultiResponse;
import com.stream.stream.user_control.ReqResUSerControl;
import com.stream.stream.user_control.service.UserControlService;
import jakarta.servlet.http.HttpServletRequest;
import lombok.AllArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@AllArgsConstructor
@RequestMapping("/users")
public class UserControlController {

    private final UserControlService userControl;

    @GetMapping
    public ResponseEntity getAllUsers(HttpServletRequest request){
        List<ReqResUSerControl.UserRes> users  = userControl.getAllUsers(request);

        return  new ResponseEntity<>(new MultiResponse<>(users), HttpStatus.OK);
    }

    @GetMapping("/errors")
    public ResponseEntity getAllUsersForTesting(HttpServletRequest request){
        List<ReqResUSerControl.ErrorRes> errors  = userControl.getAllErrors(request);

        return  new ResponseEntity<>(new MultiResponse<>(errors), HttpStatus.OK);
    }
}
