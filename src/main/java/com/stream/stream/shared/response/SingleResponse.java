package com.stream.stream.shared.response;


import lombok.AllArgsConstructor;
import lombok.Getter;


@AllArgsConstructor
@Getter
public class SingleResponse<R> {
    private R data;
}
