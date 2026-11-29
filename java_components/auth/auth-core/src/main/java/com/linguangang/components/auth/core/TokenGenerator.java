package com.linguangang.components.auth.core;

public interface TokenGenerator {
    /**
     * 这是SPI接口,默认实现为SecureRandomTokenGenerator,生成URL安全的不透明令牌
     * 
     * @return 生成的 token
     */
    String generate();
}