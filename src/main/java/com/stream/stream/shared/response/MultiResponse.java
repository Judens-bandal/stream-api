package com.stream.stream.shared.response;

import lombok.AllArgsConstructor;
import lombok.Getter;

import java.util.List;

@AllArgsConstructor
@Getter
public class MultiResponse<R> {
    private List<R> data;
}
