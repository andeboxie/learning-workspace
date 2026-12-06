package com.linguangang.components.auth.core;

import java.time.Instant;
import java.util.Map;

/**
 * 会话全量数据（由 TokenStore 存储），不可变 record
 */
public record Session(String token, String userId, String deviceType,
        Map<String, Object> claims,
        Instant loginTime, Instant lastAccessTime, Instant expireTime) {

    /**
     * 转换为对外只读视图
     */
    public SessionInfo toInfo() {
        return new SessionInfo(token, userId, deviceType, loginTime, lastAccessTime, expireTime);
    }
}
