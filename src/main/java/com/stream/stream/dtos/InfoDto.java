package com.stream.stream.dtos;

import com.fasterxml.jackson.annotation.JsonPropertyOrder;
import com.stream.stream.entity.InfoEntity;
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
        @NotBlank
        private String department;
    }
}
