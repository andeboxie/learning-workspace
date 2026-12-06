package com.linguangang.components.auth.core.exception;

/**
 * Auth 组件异常基类：携带业务错误码，供接入方统一映射 HTTP 状态
 */
public class AuthException extends RuntimeException {

    private final String errorCode;

    public AuthException(String errorCode, String message) {
        super(message);
        this.errorCode = errorCode;
    }

    public String getErrorCode() {
        return errorCode;
    }
}
