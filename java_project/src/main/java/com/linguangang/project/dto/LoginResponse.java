package com.linguangang.project.dto;

import java.time.Instant;

/**
 * 登录响应（HTTP 契约）：扁平字段，组件内部类型不越过 web 边界
 */
public record LoginResponse(String token, String userId, Instant expireTime) {
}