package com.linguangang.components.auth.core;

import org.junit.jupiter.api.Test;

import java.util.HashSet;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Token 生成器契约测试：定义 token 的质量标准（非空、URL 安全、唯一、足够长度）
 */
class TokenGeneratorTest {

    private final TokenGenerator generator = new SecureRandomTokenGenerator();

    @Test
    void 生成的token不应为空() {
        assertThat(generator.generate()).isNotBlank();
    }

    @Test
    void 生成的token应只含URL安全字符() {
        // URL 安全字符集：字母、数字、下划线、连字符（不含 + / = 等需要转义的字符）
        assertThat(generator.generate()).matches("[A-Za-z0-9_-]+");
    }

    @Test
    void 一千次生成不应重复() {
        Set<String> tokens = new HashSet<>();
        for (int i = 0; i < 1000; i++) {
            tokens.add(generator.generate());
        }
        // Set 去重后数量仍为 1000，说明无重复
        assertThat(tokens).hasSize(1000);
    }

    @Test
    void 生成的token长度应不低于32() {
        // 长度下限保证 token 熵足够，防止暴力枚举
        assertThat(generator.generate().length()).isGreaterThanOrEqualTo(32);
    }
}