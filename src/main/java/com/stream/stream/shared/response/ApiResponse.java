package com.stream.stream.shared.response;

import lombok.*;

@Builder
@Data
@NoArgsConstructor
@AllArgsConstructor
public class ApiResponse <T>{

    private int code;
    private T data;



    public static <T> ApiResponse<T> ok(T data) {
        return new ApiResponse<>(0, data);
    }

    public static <T> ApiResponse<T> error(int code) {
        return new ApiResponse<>(code, null);
    }

}
