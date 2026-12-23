package com.stream.stream.utils.exception;

import com.stream.stream.utils.ExceptionCode;
import lombok.Getter;

public class Excep extends RuntimeException {
    @Getter
    private final ExceptionCode custcode;

    public Excep(ExceptionCode custcode) {
        super(custcode.getMessage());
        this.custcode = custcode;
    }

    public Excep(ExceptionCode custcode, Throwable cause) {
        super(custcode.getMessage(), cause);
        this.custcode = custcode;
    }
}
