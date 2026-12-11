package com.linguangang.project.dto;

import java.time.LocalDateTime;

/**
 * 统一成功返回体：与 ErrorResponse 共用同一套编码体系（code 取 HTTP 语义码），
 * 成功形如 {code, message, data, timestamp}，错误体无 data 字段
 */
public class ApiResponse<T> {
    private int code;
    private String message;
    private T data;
    private LocalDateTime timestamp;

    private ApiResponse(int code, String message, T data) {
        this.code = code;
        this.message = message;
        this.data = data;
        this.timestamp = LocalDateTime.now();
    }

    public static <T> ApiResponse<T> ok(T data) {
        return new ApiResponse<>(200, "success", data);
    }

    public int getCode() {
        return code;
    }

    public String getMessage() {
        return message;
    }

    public T getData() {
        return data;
    }

    public LocalDateTime getTimestamp() {
        return timestamp;
    }
}
