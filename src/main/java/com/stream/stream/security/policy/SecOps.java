package com.stream.stream.security.policy;



import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

@Target({ElementType.METHOD, ElementType.TYPE})
@Retention(RetentionPolicy.RUNTIME)
public @interface SecOps {

    Operation value() default Operation.READ;

    enum Operation {
        READ,
        WRITE,
        DELETE
    }
}
