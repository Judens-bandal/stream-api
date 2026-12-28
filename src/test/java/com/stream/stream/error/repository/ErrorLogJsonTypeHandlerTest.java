package com.stream.stream.error.repository;

import com.stream.stream.error.exception.ExceptionCode;
import org.apache.ibatis.builder.annotation.MapperAnnotationBuilder;
import org.apache.ibatis.session.Configuration;
import org.junit.jupiter.api.Test;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.PreparedStatement;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.*;

class ErrorLogJsonTypeHandlerTest {
    @Test
    void mapperRegistersSuccessfully() {
        Configuration configuration = new Configuration();
        assertThatCode(() -> new MapperAnnotationBuilder(configuration, ErrorLogMyBatis.class).parse())
                .doesNotThrowAnyException();
    }

    @Test
    void readsFieldErrorsAndNull() throws SQLException {
        ResultSet result = mock(ResultSet.class);
        when(result.getString("field_errors")).thenReturn("{\"name\":\"Name cannot be blank\"}", null, "{bad");
        var handler = new FieldErrorsJsonTypeHandler();
        assertThat(handler.getNullableResult(result, "field_errors")).isEqualTo(Map.of("name", "Name cannot be blank"));
        assertThat(handler.getNullableResult(result, "field_errors")).isNull();
        assertThatThrownBy(() -> handler.getNullableResult(result, "field_errors")).isInstanceOf(SQLException.class);
    }

    @Test
    void readsErrorCodesAndRejectsInvalidValues() throws SQLException {
        ResultSet result = mock(ResultSet.class);
        when(result.getString("custom_code")).thenReturn(
                "{\"code\":403,\"message\":\"Forbidden\"}", null,
                "null", "{\"code\":99999,\"message\":\"unknown\"}", "{bad");
        var handler = new ExceptionCodeJsonTypeHandler();
        assertThat(handler.getNullableResult(result, "custom_code")).isEqualTo(ExceptionCode.FORBIDDEN);
        assertThat(handler.getNullableResult(result, "custom_code")).isNull();
        assertThat(handler.getNullableResult(result, "custom_code")).isNull();
        assertThatThrownBy(() -> handler.getNullableResult(result, "custom_code")).isInstanceOf(SQLException.class);
        assertThatThrownBy(() -> handler.getNullableResult(result, "custom_code")).isInstanceOf(SQLException.class);
    }

    @Test
    void serializedCodeIsReadBackCorrectly() throws SQLException {
        PreparedStatement statement = mock(PreparedStatement.class);
        ResultSet result = mock(ResultSet.class);
        var handler = new ExceptionCodeJsonTypeHandler();
        handler.setNonNullParameter(statement, 1, ExceptionCode.USER_FETCH_ERR, null);
        var json = org.mockito.ArgumentCaptor.forClass(String.class);
        verify(statement).setString(eq(1), json.capture());
        when(result.getString("custom_code")).thenReturn(json.getValue());
        assertThat(handler.getNullableResult(result, "custom_code")).isEqualTo(ExceptionCode.USER_FETCH_ERR);
    }
}
