package com.linguangang.components.auth.core;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.Optional;

import com.linguangang.components.auth.core.exception.InvalidTokenException;
import com.linguangang.components.auth.core.exception.TokenExpiredException;

/**
 * 门面默认实现：唯一的时间决策者（Clock 注入，TDD 可测），存储细节全部下沉 TokenStore
 */
public class DefaultAuthFacade implements AuthFacade {

    private final TokenStore tokenStore;
    private final TokenGenerator tokenGenerator;
    private final Authenticator authenticator;
    private final AuthProperties properties;
    private final Clock clock;

    public DefaultAuthFacade(TokenStore tokenStore, TokenGenerator tokenGenerator,
            Authenticator authenticator, AuthProperties properties, Clock clock) {
        this.tokenStore = tokenStore;
        this.tokenGenerator = tokenGenerator;
        this.authenticator = authenticator;
        this.properties = properties;
        this.clock = clock;
    }

    @Override
    public LoginResult login(LoginRequest request) {
        Authentication authentication = authenticator.authenticate(request);
        String token = tokenGenerator.generate();
        Instant now = clock.instant();
        Duration ttl = properties.ttl();
        Session session = new Session(token, authentication.userId(), request.deviceType(),
                authentication.claims(), now, now, now.plus(ttl));
        tokenStore.save(session, ttl);
        return new LoginResult(token, session.toInfo());
    }

    @Override
    public SessionInfo validate(String token) {
        Optional<Session> found = tokenStore.find(token);
        if (found.isEmpty()) {
            throw new InvalidTokenException("token 不存在或已失效");
        }
        Session session = found.get();
        Instant now = clock.instant();
        if (session.expireTime().isBefore(now)) {
            tokenStore.remove(token);
            throw new TokenExpiredException("token 已过期");
        }
        tokenStore.renew(token, now, properties.ttl());
        // 回读续期后的会话，保证返回值的 lastAccessTime/expireTime 反映本次续期结果
        return tokenStore.find(token).orElseThrow().toInfo();
    }

    @Override
    public void logout(String token) {
        tokenStore.remove(token);
    }
}