package com.stream.stream.error.repository;

import com.stream.stream.error.exception.ExceptionCode;
import org.apache.ibatis.type.BaseTypeHandler;
import org.apache.ibatis.type.JdbcType;
import tools.jackson.core.JacksonException;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

import java.sql.CallableStatement;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;

public class ExceptionCodeJsonTypeHandler extends BaseTypeHandler<ExceptionCode> {
    private static final JsonMapper JSON = JsonMapper.builder().build();

    @Override
    public void setNonNullParameter(PreparedStatement statement, int index, ExceptionCode value, JdbcType jdbcType)
            throws SQLException {
        try {
            statement.setString(index, JSON.writeValueAsString(value));
        } catch (JacksonException ex) {
            throw new SQLException("Unable to serialize error code", ex);
        }
    }

    @Override
    public ExceptionCode getNullableResult(ResultSet result, String column) throws SQLException {
        return parse(result.getString(column));
    }

    @Override
    public ExceptionCode getNullableResult(ResultSet result, int column) throws SQLException {
        return parse(result.getString(column));
    }

    @Override
    public ExceptionCode getNullableResult(CallableStatement statement, int column) throws SQLException {
        return parse(statement.getString(column));
    }

    private ExceptionCode parse(String json) throws SQLException {
        if (json == null) {
            return null;
        }
        try {
            JsonNode root = JSON.readTree(json);
            if (root != null && root.isNull()) {
                return null;
            }
            JsonNode code = root == null ? null : root.get("code");
            if (code != null && code.isIntegralNumber() && code.canConvertToInt()) {
                for (ExceptionCode candidate : ExceptionCode.values()) {
                    if (candidate.getStatus() == code.intValue()) {
                        return candidate;
                    }
                }
            }
        } catch (JacksonException ex) {
            throw new SQLException("Unable to parse error code JSON", ex);
        }
        throw new SQLException("Unknown or invalid error code JSON");
    }
}
