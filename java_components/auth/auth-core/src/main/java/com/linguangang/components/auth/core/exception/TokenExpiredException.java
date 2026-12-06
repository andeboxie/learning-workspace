package com.linguangang.components.auth.core.exception;

/**
 * AUTH_003：token 已过期（validate 惰性判断时发现）
 */
public class TokenExpiredException extends AuthException {
    public TokenExpiredException(String message) {
        super("AUTH_003", message);
    }
}
