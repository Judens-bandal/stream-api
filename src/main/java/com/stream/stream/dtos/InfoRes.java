package com.stream.stream.dtos;

import com.fasterxml.jackson.annotation.JsonPropertyOrder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
public class InfoRes {


    @Data
    public static class InfoMainRes{
        private int id;
        private String name;
        private String department;
    }

    @Data
    @JsonPropertyOrder({"department", "id", "name"})
    public static class InfoName{
        private int id;
        private String name;
    }

//
    @Data
    public static class InfoDept{
        private int id;
        private String department;
    }


}


