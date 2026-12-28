package com.stream.stream.error.web;

import com.stream.stream.error.exception.ExceptionCode;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

@Target(ElementType.METHOD)
@Retention(RetentionPolicy.RUNTIME)
public @interface ValidationErrorCode {
    ExceptionCode value();
}
