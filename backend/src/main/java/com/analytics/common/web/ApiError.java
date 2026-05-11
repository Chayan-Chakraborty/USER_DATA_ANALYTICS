package com.analytics.common.web;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.Instant;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class ApiError {
    private int status;
    private String error;
    private String message;
    private String path;
    private Instant timestamp = Instant.now();

    public ApiError(int status, String error, String message, String path) {
        this(status, error, message, path, Instant.now());
    }
}
