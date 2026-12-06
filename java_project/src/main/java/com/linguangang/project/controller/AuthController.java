package com.linguangang.project.controller;

import java.util.Map;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.linguangang.components.auth.core.AuthFacade;
import com.linguangang.components.auth.core.LoginResult;
import com.linguangang.project.dto.LoginRequest;
import com.linguangang.project.dto.LoginResponse;

/**
 * 登录接口：编排逻辑全部在组件 AuthFacade，控制器只做 HTTP 契约与组件契约的转换
 */
@RestController
@RequestMapping("/api/auth")
public class AuthController {

    private final AuthFacade authFacade;

    public AuthController(AuthFacade authFacade) {
        this.authFacade = authFacade;
    }

    @PostMapping("/login")
    public ResponseEntity<LoginResponse> login(@RequestBody LoginRequest request) {
        // 与组件库的 LoginRequest 同名不同类：HTTP 契约与组件契约隔离，转换在此显式完成
        com.linguangang.components.auth.core.LoginRequest coreRequest = new com.linguangang.components.auth.core.LoginRequest(
                Map.of("username", String.valueOf(request.username()),
                        "password", String.valueOf(request.password())),
                request.deviceType() == null ? "web" : request.deviceType());
        LoginResult result = authFacade.login(coreRequest);
        return ResponseEntity.ok(new LoginResponse(
                result.token(),
                result.sessionInfo().userId(),
                result.sessionInfo().expireTime()));
    }

    /**
     * 登出：拦截器已先行校验 token 有效性；成功返回 204 无内容
     */
    @PostMapping("/logout")
    public ResponseEntity<Void> logout(@RequestHeader("Authorization") String authorization) {
        // Bearer 前缀固定 7 字符，与 AuthInterceptor 同规则；组件层 logout 幂等
        String token = authorization.substring(7).trim();
        authFacade.logout(token);
        return ResponseEntity.noContent().build();
    }
}