package com.linguangang.project.exception;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;
import org.springframework.web.servlet.resource.NoResourceFoundException;

import com.linguangang.components.auth.core.exception.AuthException;
import com.linguangang.project.dto.ErrorResponse;

@RestControllerAdvice
public class GlobalExceptionHandler {
    private static final Logger log = LoggerFactory.getLogger(GlobalExceptionHandler.class);

    @ExceptionHandler(IllegalArgumentException.class)
    @ResponseStatus(HttpStatus.BAD_REQUEST)
    public ErrorResponse handleIllegalArgument(IllegalArgumentException e) {
        return new ErrorResponse(e.getMessage(), 400);
    }

    /**
     * 请求体 JSON 畸形或字段类型不匹配：统一 400，
     * 原会走 Spring 默认 {timestamp,status,error,path} 格式（错误格式两套并存）
     */
    @ExceptionHandler(HttpMessageNotReadableException.class)
    @ResponseStatus(HttpStatus.BAD_REQUEST)
    public ErrorResponse handleNotReadable(HttpMessageNotReadableException e) {
        return new ErrorResponse("请求体格式错误", 400);
    }

    /**
     * 路径参数类型不匹配（如 /api/tasks/abc 传入非数字）：统一 400
     */
    @ExceptionHandler(MethodArgumentTypeMismatchException.class)
    @ResponseStatus(HttpStatus.BAD_REQUEST)
    public ErrorResponse handleTypeMismatch(MethodArgumentTypeMismatchException e) {
        return new ErrorResponse("参数类型错误: " + e.getName(), 400);
    }

    /**
     * 未知路径统一 404；必须显式声明：Boot 3.2+ 若只靠 Exception 兜底，
     * NoResourceFoundException 会被吞成 500
     */
    @ExceptionHandler(NoResourceFoundException.class)
    @ResponseStatus(HttpStatus.NOT_FOUND)
    public ErrorResponse handleNoResource(NoResourceFoundException e) {
        return new ErrorResponse("资源不存在", 404);
    }

    /**
     * 兜底：未预期异常统一 500；日志保留完整现场，响应不向前端泄露异常细节
     */
    @ExceptionHandler(Exception.class)
    @ResponseStatus(HttpStatus.INTERNAL_SERVER_ERROR)
    public ErrorResponse handleUnexpected(Exception e) {
        log.error("未处理异常", e);
        return new ErrorResponse("服务器内部错误", 500);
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
