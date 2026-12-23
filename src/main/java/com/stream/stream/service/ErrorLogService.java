package com.stream.stream.service;

import com.stream.stream.repo.ErrorLogMyBatis;
import com.stream.stream.utils.ErrorResponse;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.dao.DataAccessException;
import org.springframework.stereotype.Service;
import tools.jackson.core.JacksonException;
import tools.jackson.databind.json.JsonMapper;

@Slf4j
@Service
@RequiredArgsConstructor
public class ErrorLogService {
    private final ErrorLogMyBatis errorLogMyBatis;
    private final JsonMapper jsonMapper;

    public void record(ErrorResponse body) {
        try {
            String code = body.getCustom_code() == null ? null : jsonMapper.writeValueAsString(body.getCustom_code());
            String fieldErrors = body.getField_errors() == null ? null : jsonMapper.writeValueAsString(body.getField_errors());
            if (errorLogMyBatis.insertErrorLog(body, code, fieldErrors) != 1) {
                log.error("Failed to persist error log: no row inserted for {} {}", body.getMethod(), body.getUri());
            }
        } catch (DataAccessException | JacksonException ex) {
            log.error("Failed to persist error log for {} {}", body.getMethod(), body.getUri(), ex);
        }
    }
}
