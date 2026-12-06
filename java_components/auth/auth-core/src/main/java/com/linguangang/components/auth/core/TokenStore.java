package com.linguangang.components.auth.core;

import java.time.Duration;
import java.time.Instant;
import java.util.Optional;
import java.util.Set;

/**
 * 会话存储 SPI：迭代 1 内存实现，迭代 3 换 Redis 时接口不变（键设计已同构）
 */
public interface TokenStore {

    /**
     * 保存会话并登记用户索引（幂等）
     */
    void save(Session session, Duration ttl);

    /**
     * 按 token 取会话；不做过期语义判断，原样返回
     */
    Optional<Session> find(String token);

    /**
     * 滑动续期：expireTime 刷为 now+ttl，lastAccessTime 刷为 now
     */
    void renew(String token, Instant now, Duration ttl);

    /**
     * 删除会话并同步清理用户索引
     */
    void remove(String token);

    /**
     * 用户索引登记（幂等）
     */
    void addTokenToUser(String userId, String token);

    /**
     * 用户索引清理（幂等）
     */
    void removeTokenFromUser(String userId, String token);

    /**
     * 查询某用户当前登记的全部 token
     */
    Set<String> findTokensByUser(String userId);
}