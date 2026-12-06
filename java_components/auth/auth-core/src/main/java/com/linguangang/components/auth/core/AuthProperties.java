package com.linguangang.components.auth.core;

import java.time.Duration;

/**
 * 组件配置：会话 TTL（滑动续期基准）；多端登录模式留迭代 2
 */
public record AuthProperties(Duration ttl) {

    public AuthProperties {
        if (ttl == null || ttl.isZero() || ttl.isNegative()) {
            throw new IllegalArgumentException("ttl 必须为正时长");
        }
    }

    /**
     * 默认配置：ttl 30 分钟（设计文档第 8 节）
     */
    public static AuthProperties ofDefault() {
        return new AuthProperties(Duration.ofMinutes(30));
    }
}