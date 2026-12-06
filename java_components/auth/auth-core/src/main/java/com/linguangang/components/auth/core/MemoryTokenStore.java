package com.linguangang.components.auth.core;

import java.time.Duration;
import java.time.Instant;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

/**
 * 内存存储实现：ConcurrentHashMap + newKeySet；TTL 靠 expireTime 惰性判断（门面负责），不做后台清理线程
 */
public class MemoryTokenStore implements TokenStore {

    private final Map<String, Session> sessions = new ConcurrentHashMap<>();
    private final Map<String, Set<String>> userTokenIndex = new ConcurrentHashMap<>();

    @Override
    public void save(Session session, Duration ttl) {
        sessions.put(session.token(), session);
        addTokenToUser(session.userId(), session.token());
    }

    @Override
    public Optional<Session> find(String token) {
        return Optional.ofNullable(sessions.get(token));
    }

    @Override
    public void renew(String token, Instant now, Duration ttl) {
        Session old = sessions.get(token);
        if (old == null) {
            return;
        }
        Session renewed = new Session(old.token(), old.userId(), old.deviceType(),
                old.claims(), old.loginTime(), now, now.plus(ttl));
        sessions.put(token, renewed);
    }

    @Override
    public void remove(String token) {
        Session removed = sessions.remove(token);
        if (removed != null) {
            removeTokenFromUser(removed.userId(), token);
        }
    }

    @Override
    public void addTokenToUser(String userId, String token) {
        userTokenIndex.computeIfAbsent(userId, k -> ConcurrentHashMap.newKeySet()).add(token);
    }

    @Override
    public void removeTokenFromUser(String userId, String token) {
        userTokenIndex.computeIfPresent(userId, (k, tokens) -> {
            tokens.remove(token);
            return tokens.isEmpty() ? null : tokens;
        });
    }

    @Override
    public Set<String> findTokensByUser(String userId) {
        Set<String> tokens = userTokenIndex.get(userId);
        return tokens == null ? Set.of() : Set.copyOf(tokens);
    }
}