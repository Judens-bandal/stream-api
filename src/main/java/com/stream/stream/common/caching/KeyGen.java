package com.stream.stream.common.caching;

import org.apache.ibatis.executor.Executor;
import org.apache.ibatis.mapping.MappedStatement;
import org.jspecify.annotations.Nullable;
import org.springframework.cache.interceptor.KeyGenerator;
import org.springframework.stereotype.Component;

import java.lang.reflect.Method;
import java.sql.Statement;
import java.util.StringJoiner;

@Component("keyGen")
public class KeyGen implements KeyGenerator {

    @Override
    public Object generate(Object target, Method method, @Nullable Object... params) {
        StringJoiner joiner = new StringJoiner(":");
        joiner.add(target.getClass().getSimpleName());
        joiner.add(method.getName());
        for (Object param : params) {
            joiner.add(param == null ? "NULL" : param.toString());
        }
        return joiner.toString();
    }
}
