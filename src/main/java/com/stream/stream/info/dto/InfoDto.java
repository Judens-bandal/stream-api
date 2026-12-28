package com.stream.stream.info.dto;

import com.fasterxml.jackson.annotation.JsonPropertyOrder;
import com.stream.stream.info.entity.InfoEntity;
import jakarta.validation.constraints.NotBlank;
import lombok.*;


@Builder
//@NoArgsConstructor
//@AllArgsConstructor
public class InfoDto {
    @Data
    public static class InfoReq{
        @NotBlank(message = "Name cannot be blank")
        private String name;
        @NotBlank(message = "Department cannot be blank")
        private String department;
    }

    @Data
    public static class InfoReqWithId{
//        private int id;
        @NotBlank(message = "Name cannot be blank")
        private String name;
        @NotBlank(message = "Department cannot be blank")
        private String department;
    }

}
