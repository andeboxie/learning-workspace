package com.linguangang.components.auth.core.exception;

/**
 * AUTH_001：Authenticator 认证失败（用户名密码错误等）
 */
public class LoginFailedException extends AuthException {

    public LoginFailedException(String message) {
        super("AUTH_001", message);
    }
}
