package com.linguangang.components.auth.core;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.Duration;
import java.time.Instant;
import java.util.Map;
import java.util.Optional;

import org.junit.jupiter.api.Test;

class MemoryTokenStoreTest {

    private final MemoryTokenStore store = new MemoryTokenStore();
    private final Instant t0 = Instant.parse("2026-12-07T08:00:00Z");
    private final Duration ttl = Duration.ofMinutes(30);

    private Session session(String token) {
        return new Session(token, "user-1", "web", Map.of(), t0, t0, t0.plus(ttl));
    }

    // 用例 5：save 后 find 原样取回
    @Test
    void saveThenFindReturnsOriginalSession() {
        Session original = session("token-a");
        store.save(original, ttl);

        Optional<Session> found = store.find("token-a");

        assertThat(found).contains(original);
    }

    // 用例 6：不存在返回 empty
    @Test
    void findMissingTokenReturnsEmpty() {
        assertThat(store.find("no-such-token")).isEmpty();
    }

    // 用例 7：renew 更新时间字段（lastAccessTime=now，expireTime=now+ttl）
    @Test
    void renewUpdatesTimeFields() {
        store.save(session("token-a"), ttl);
        Instant now = t0.plus(Duration.ofMinutes(10));

        store.renew("token-a", now, ttl);

        Session renewed = store.find("token-a").orElseThrow();
        assertThat(renewed.lastAccessTime()).isEqualTo(now);
        assertThat(renewed.expireTime()).isEqualTo(now.plus(ttl));
        assertThat(renewed.loginTime()).isEqualTo(t0);
    }

    // 用例 8：remove 后 find 为空且索引同步清理
    @Test
    void removeClearsSessionAndUserIndex() {
        store.save(session("token-a"), ttl);
        store.save(session("token-b"), ttl);

        store.remove("token-a");

        assertThat(store.find("token-a")).isEmpty();
        assertThat(store.findTokensByUser("user-1")).containsExactly("token-b");
        store.remove("token-b");
        assertThat(store.findTokensByUser("user-1")).isEmpty();
    }
}