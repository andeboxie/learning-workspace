package com.linguangang.components.auth.core.exception;

/**
 * AUTH_002：token 不存在、非法、已登出或已被踢出
 */
public class InvalidTokenException extends AuthException {
    public InvalidTokenException(String message) {
        super("AUTH_002", message);
    }
}
