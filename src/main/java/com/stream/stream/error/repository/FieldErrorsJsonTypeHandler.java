package com.stream.stream.error.repository;

import org.apache.ibatis.type.BaseTypeHandler;
import org.apache.ibatis.type.JdbcType;
import tools.jackson.core.JacksonException;
import tools.jackson.core.type.TypeReference;
import tools.jackson.databind.json.JsonMapper;

import java.sql.CallableStatement;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.Map;

public class FieldErrorsJsonTypeHandler extends BaseTypeHandler<Map<String, String>> {
    private static final JsonMapper JSON = JsonMapper.builder().build();
    private static final TypeReference<Map<String, String>> TYPE = new TypeReference<>() {};

    @Override
    public void setNonNullParameter(PreparedStatement statement, int index, Map<String, String> value, JdbcType jdbcType)
            throws SQLException {
        try {
            statement.setString(index, JSON.writeValueAsString(value));
        } catch (JacksonException ex) {
            throw new SQLException("Unable to serialize field errors", ex);
        }
    }

    @Override
    public Map<String, String> getNullableResult(ResultSet result, String column) throws SQLException {
        return parse(result.getString(column));
    }

    @Override
    public Map<String, String> getNullableResult(ResultSet result, int column) throws SQLException {
        return parse(result.getString(column));
    }

    @Override
    public Map<String, String> getNullableResult(CallableStatement statement, int column) throws SQLException {
        return parse(statement.getString(column));
    }

    private Map<String, String> parse(String json) throws SQLException {
        if (json == null) {
            return null;
        }
        try {
            return JSON.readValue(json, TYPE);
        } catch (JacksonException ex) {
            throw new SQLException("Unable to parse field errors JSON", ex);
        }
    }
}
