package com.linguangang.components.auth.core;

import java.util.Map;

/**
 * 认证结果：用户标识 + 业务 claims（透传进会话）
 */
public record Authentication(String userId, Map<String, Object> claims) {

}
