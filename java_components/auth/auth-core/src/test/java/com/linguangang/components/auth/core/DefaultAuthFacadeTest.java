package com.linguangang.components.auth.core;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneId;
import java.time.ZoneOffset;
import java.util.Map;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import com.linguangang.components.auth.core.exception.InvalidTokenException;
import com.linguangang.components.auth.core.exception.LoginFailedException;
import com.linguangang.components.auth.core.exception.TokenExpiredException;

class DefaultAuthFacadeTest {

    private static final Instant T0 = Instant.parse("2026-12-07T08:00:00Z");
    private static final Duration TTL = Duration.ofMinutes(30);

    private MemoryTokenStore store;
    private MutableClock clock;
    private DefaultAuthFacade facade;

    /**
     * 测试专用可拨动时钟：手动推进时间，驱动过期与续期场景
     */
    private static final class MutableClock extends Clock {

        private Instant now;

        MutableClock(Instant start) {
            this.now = start;
        }

        void advanceTo(Instant instant) {
            this.now = instant;
        }

        @Override
        public ZoneId getZone() {
            return ZoneOffset.UTC;
        }

        @Override
        public Clock withZone(ZoneId zone) {
            return this;
        }

        @Override
        public Instant instant() {
            return now;
        }
    }

    @BeforeEach
    void setUp() {
        store = new MemoryTokenStore();
        clock = new MutableClock(T0);
        Authenticator authenticator = request -> {
            if ("secret".equals(request.credentials().get("password"))) {
                return new Authentication("user-1", Map.of());
            }
            throw new LoginFailedException("用户名或密码错误");
        };
        facade = new DefaultAuthFacade(store, new SecureRandomTokenGenerator(),
                authenticator, AuthProperties.ofDefault(), clock);
    }

    private LoginRequest loginRequest() {
        return new LoginRequest(Map.of("username", "user-1", "password", "secret"), "web");
    }

    // 用例 10：login 成功——token 非空、会话入库、SessionInfo 字段正确
    @Test
    void loginSuccessStoresSessionAndReturnsCorrectInfo() {
        LoginResult result = facade.login(loginRequest());

        assertThat(result.token()).isNotBlank();
        assertThat(store.find(result.token())).isPresent();
        assertThat(result.sessionInfo().userId()).isEqualTo("user-1");
        assertThat(result.sessionInfo().deviceType()).isEqualTo("web");
        assertThat(result.sessionInfo().loginTime()).isEqualTo(T0);
        assertThat(result.sessionInfo().expireTime()).isEqualTo(T0.plus(TTL));
    }

    // 用例 11：认证失败——LoginFailedException 上抛且无会话产生
    @Test
    void loginFailureThrowsAndProducesNoSession() {
        LoginRequest badRequest = new LoginRequest(Map.of("username", "user-1", "password", "wrong"), "web");

        assertThatThrownBy(() -> facade.login(badRequest))
                .isInstanceOf(LoginFailedException.class);
        assertThat(store.findTokensByUser("user-1")).isEmpty();
    }

    // 用例 14：validate 滑动续期——expireTime 被刷新为 now+ttl
    @Test
    void validateSlidesExpirationForward() {
        LoginResult result = facade.login(loginRequest());
        Instant t1 = T0.plus(Duration.ofMinutes(10));
        clock.advanceTo(t1);

        SessionInfo info = facade.validate(result.token());

        assertThat(info.lastAccessTime()).isEqualTo(t1);
        assertThat(store.find(result.token()).orElseThrow().expireTime()).isEqualTo(t1.plus(TTL));
    }

    // 用例 15：validate 过期 token——TokenExpiredException 且会话与索引被清理
    @Test
    void validateExpiredTokenThrowsAndCleansUp() {
        LoginResult result = facade.login(loginRequest());
        clock.advanceTo(T0.plus(TTL).plusSeconds(1));

        assertThatThrownBy(() -> facade.validate(result.token()))
                .isInstanceOf(TokenExpiredException.class);
        assertThat(store.find(result.token())).isEmpty();
        assertThat(store.findTokensByUser("user-1")).isEmpty();
    }

    // 用例 16：validate 不存在 token——InvalidTokenException
    @Test
    void validateUnknownTokenThrowsInvalidToken() {
        assertThatThrownBy(() -> facade.validate("no-such-token"))
                .isInstanceOf(InvalidTokenException.class);
    }

    // 用例 17：logout 后 token 失效；重复 logout 幂等
    @Test
    void logoutInvalidatesTokenAndIsIdempotent() {
        LoginResult result = facade.login(loginRequest());

        facade.logout(result.token());

        assertThatThrownBy(() -> facade.validate(result.token()))
                .isInstanceOf(InvalidTokenException.class);
        assertThatCode(() -> facade.logout(result.token())).doesNotThrowAnyException();
    }
}