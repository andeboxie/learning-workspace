package com.linguangang.components.auth.core;

import java.time.Instant;

/**
 * 会话对外只读视图：不暴露内部可变状态
 */
public record SessionInfo(String token, String userId, String deviceType, Instant loginTime, Instant lastAccessTime,
        Instant expireTime) {

}
