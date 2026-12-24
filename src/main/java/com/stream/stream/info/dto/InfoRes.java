package com.stream.stream.info.dto;

import com.fasterxml.jackson.annotation.JsonPropertyOrder;
import lombok.*;

import java.util.List;

@Data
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

    @Data
    @Builder
    @JsonPropertyOrder({"data", "page", "size", "totLms", "totPgs", "hsNxt", "hsPres"})
    public static class PagedRes<T> {
        private List<T> data;
        private int page;
        private int size;
        private long totLms;
        private int totPgs;
        private boolean hsNxt;
        private boolean hsPres;

        public static <T> PagedRes<T> of(List<T> data, int page, int size, long totalElements) {
            int totalPages = size <= 0 ? 0 : (int) Math.ceil((double) totalElements / size);
            boolean hasNext = totalPages > 0 && page < totalPages;
            boolean hasPrevious = page > 1 && totalPages > 0;
            return PagedRes.<T>builder()
                    .data(data)
                    .page(page)
                    .size(size)
                    .totLms(totalElements)
                    .totPgs(totalPages)
                    .hsNxt(hasNext)
                    .hsPres(hasPrevious)
                    .build();
        }
    }


}


