package com.exam.auth_demo.controller;

import java.util.Map;
import java.util.UUID;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import com.exam.auth_demo.token.TokenStore;

/**
 * 登录接口：自包含版，校验固定账号后签发随机 token 存入内存存储
 */
@RestController
@RequestMapping("/api/auth")
public class AuthController {

    /** token 存储由构造器注入，登录成功时写入 */
    private final TokenStore tokenStore;

    public AuthController(TokenStore tokenStore) {
        this.tokenStore = tokenStore;
    }

    /** 登录请求体 */
    public record LoginRequest(String username, String password) {
    }

    /** 登录响应体 */
    public record LoginResponse(String token, String userId) {
    }

    @PostMapping("/login")
    public ResponseEntity<?> login(@RequestBody LoginRequest request) {
        if (!"admin".equals(request.username()) || !"admin123".equals(request.password())) {
            return ResponseEntity.status(401).body(Map.of("message", "用户名或密码错误"));
        }
        String token = UUID.randomUUID().toString();
        tokenStore.save(token, request.username());
        return ResponseEntity.ok(new LoginResponse(token, request.username()));
    }
}
