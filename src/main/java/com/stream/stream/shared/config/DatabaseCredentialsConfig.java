package com.stream.stream.shared.config;

import org.springframework.beans.factory.config.BeanFactoryPostProcessor;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.env.Environment;

@Configuration(proxyBeanMethods = false)
public class DatabaseCredentialsConfig {
    @Bean
    static BeanFactoryPostProcessor validateDatabaseCredentials(Environment environment) {
        return beanFactory -> {
            for (String key : new String[]{"DB_USERNAME", "DB_PASSWORD"}) {
                String value = environment.getProperty(key);
                if (value == null || value.isBlank()) {
                    throw new IllegalStateException(key + " must be set and non-blank");
                }
            }
        };
    }
}
