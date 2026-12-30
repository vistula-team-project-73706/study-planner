package com.studyplanner.error;

import java.util.Map;

/** Every API error has the same shape. "fields" is filled for validation errors. */
public record ErrorResponse(String message, Map<String, String> fields) {

    public ErrorResponse(String message) {
        this(message, Map.of());
    }
}
