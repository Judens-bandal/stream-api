package com.stream.stream.error.exception;

import com.fasterxml.jackson.annotation.JsonFormat;
import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.Getter;

@Getter
@JsonFormat(shape = JsonFormat.Shape.OBJECT)
public enum ExceptionCode {
    SUCCESS(0, "Success"),
    BAD_REQUEST(400, "Bad Request"),
    UNAUTHORIZED(401, "Unauthorized"),
    FORBIDDEN(403, "Forbidden"),
    NOT_FOUND(404, "Not Found"),
    CONFLICT(409, "Conflict"),
    TOO_MANY_REQUESTS(429, "Too Many Requests"),
    INTERNAL_SERVER_ERROR(500, "Internal Server Error"),

    CREATE_INFO_ERR(1000, "Failed to create info"),
    UPDATE_INFO_ERR(1001, "Failed to update info"),
    INFO_NOT_FOUND(1003, "Info not found"),
    INFO_FETCH_ERR(1004, "Failed to fetch info"),
    DELETE_INFO_ERR(1002, "Failed to delete info"),

//    user
    USER_FETCH_ERR(2000,"Failed to fetch user");
    private final int status;
    private final String message;

    ExceptionCode(int code, String message) {
        this.status = code;
        this.message = message;
    }

    @JsonProperty("code")
    public int getStatus() {
        return status;
    }
}
