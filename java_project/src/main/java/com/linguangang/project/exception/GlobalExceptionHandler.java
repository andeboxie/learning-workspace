package com.linguangang.project.exception;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestControllerAdvice;

import com.linguangang.components.auth.core.exception.AuthException;
import com.linguangang.project.dto.ErrorResponse;

@RestControllerAdvice
public class GlobalExceptionHandler {

    @ExceptionHandler(IllegalArgumentException.class)
    @ResponseStatus(HttpStatus.BAD_REQUEST)
    public ErrorResponse handleIllegalArgument(IllegalArgumentException e) {
        return new ErrorResponse(e.getMessage(), 400);
    }

    /**
     * Auth 组件异常统一映射 401（错误码可经 e.getErrorCode() 取得）；
     * 将来某类需不同状态码时，为具体异常单独加 handler，Spring 自动优先匹配更精确类型
     */
    @ExceptionHandler(AuthException.class)
    @ResponseStatus(HttpStatus.UNAUTHORIZED)
    public ErrorResponse handleAuth(AuthException e) {
        return new ErrorResponse(e.getMessage(), 401);
    }
}
