package com.jobtracker.dto;

import com.fasterxml.jackson.annotation.JsonInclude;

import java.time.Instant;
import java.util.Map;

/** Every error from the API has this shape, so clients can handle it in one place. */
@JsonInclude(JsonInclude.Include.NON_NULL)
public record ErrorResponse(int status, String error, String message,
                            Map<String, String> fieldErrors, Instant timestamp) {

    public static ErrorResponse of(int status, String error, String message) {
        return new ErrorResponse(status, error, message, null, Instant.now());
    }

    public static ErrorResponse withFields(int status, String error, String message,
                                           Map<String, String> fieldErrors) {
        return new ErrorResponse(status, error, message, fieldErrors, Instant.now());
    }
}
