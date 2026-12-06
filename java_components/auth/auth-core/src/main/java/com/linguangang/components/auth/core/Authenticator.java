package com.linguangang.components.auth.core;

/**
 * 认证 SPI：业务系统实现具体认证方式（密码/短信/扫码），失败抛 LoginFailedException
 */
@FunctionalInterface
public interface Authenticator {
    Authentication authenticate(LoginRequest request);
}
