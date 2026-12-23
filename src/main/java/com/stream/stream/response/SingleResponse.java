package com.stream.stream.response;


import lombok.AllArgsConstructor;
import lombok.Getter;


@AllArgsConstructor
@Getter
public class SingleResponse<R> {
    private R data;
}
