package com.stream.stream.shared.config;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.config.BeanFactoryPostProcessor;
import org.springframework.mock.env.MockEnvironment;

import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class DatabaseCredentialsConfigTest {
    @Test
    void requiresBothNonBlankCredentials() {
        MockEnvironment env = new MockEnvironment();
        BeanFactoryPostProcessor validator = DatabaseCredentialsConfig.validateDatabaseCredentials(env);
        assertThatThrownBy(() -> validator.postProcessBeanFactory(null))
                .isInstanceOf(IllegalStateException.class).hasMessage("DB_USERNAME must be set and non-blank");

        env.setProperty("DB_USERNAME", "test-user");
        env.setProperty("DB_PASSWORD", " ");
        assertThatThrownBy(() -> validator.postProcessBeanFactory(null))
                .isInstanceOf(IllegalStateException.class).hasMessage("DB_PASSWORD must be set and non-blank");

        env.setProperty("DB_PASSWORD", "test-password");
        assertThatCode(() -> validator.postProcessBeanFactory(null)).doesNotThrowAnyException();
    }
}
