package com.linguangang.project.config;

import java.time.Clock;
import java.time.Duration;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import com.linguangang.components.auth.core.AuthFacade;
import com.linguangang.components.auth.core.AuthProperties;
import com.linguangang.components.auth.core.Authenticator;
import com.linguangang.components.auth.core.DefaultAuthFacade;
import com.linguangang.components.auth.core.MemoryTokenStore;
import com.linguangang.components.auth.core.SecureRandomTokenGenerator;
import com.linguangang.components.auth.core.TokenStore;
import com.linguangang.project.auth.MemoryAuthenticator;

/**
 * Auth 组件手动装配：starter 自动装配留迭代 3，当前由业务侧显式组装五件依赖
 */
@Configuration
public class AuthConfig {

    @Bean
    public MemoryAuthenticator memoryAuthenticator() {
        return new MemoryAuthenticator();
    }

    @Bean
    public TokenStore tokenStore() {
        return new MemoryTokenStore();
    }

    @Bean
    public AuthFacade authFacade(TokenStore tokenStore, Authenticator authenticator,
            @Value("${auth.ttl:30m}") Duration ttl) {
        return new DefaultAuthFacade(
                tokenStore,
                new SecureRandomTokenGenerator(),
                authenticator,
                new AuthProperties(ttl),
                Clock.systemUTC());
    }
}