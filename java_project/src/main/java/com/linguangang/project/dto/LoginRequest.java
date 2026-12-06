package com.linguangang.project.dto;

/**
 * 登录请求（HTTP 契约）：deviceType 可选，缺省按 web 处理
 */
public record LoginRequest(String username, String password, String deviceType) {
}