package com.stream.stream.user_control;

import com.fasterxml.jackson.annotation.JsonPropertyOrder;
import lombok.Data;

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

}
