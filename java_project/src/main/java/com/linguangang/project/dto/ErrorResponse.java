package com.linguangang.project.dto;

import java.time.LocalDateTime;

public class ErrorResponse {
    private String message;
    private int code;
    private LocalDateTime timestamp;

    public ErrorResponse(String message, int code) {
        this.message = message;
        this.code = code;
        this.timestamp = LocalDateTime.now();
    }

    public String getMessage() {
        return message;
    }

    public int getCode() {
        return code;
    }

    public LocalDateTime getTimestamp() {
        return timestamp;
    }
}
