package com.linguangang.project.auth;

import java.util.Map;

import com.linguangang.components.auth.core.Authentication;
import com.linguangang.components.auth.core.Authenticator;
import com.linguangang.components.auth.core.LoginRequest;
import com.linguangang.components.auth.core.exception.LoginFailedException;

/**
 * 认证 SPI 业务实现：内存用户表，学习用明文口令；生产环境必须换 BCrypt 等加密存储
 */
public class MemoryAuthenticator implements Authenticator {

    private final Map<String, String> users = Map.of(
            "admin", "admin123",
            "user", "user123");

    @Override
    public Authentication authenticate(LoginRequest request) {
        String username = String.valueOf(request.credentials().get("username"));
        String password = String.valueOf(request.credentials().get("password"));
        String stored = users.get(username);
        if (stored == null || !stored.equals(password)) {
            throw new LoginFailedException("用户名或密码错误");
        }
        return new Authentication(username, Map.of());
    }
}