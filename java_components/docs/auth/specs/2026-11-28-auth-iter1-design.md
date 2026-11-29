# 登录会话组件 · 迭代 1 设计规格（auth-core · Opaque Token）

- 日期：2026-11-28
- 状态：待审查
- 范围：auth-core 模块（纯 Java，禁止任何 Spring 依赖）
- 坐标：com.linguangang.components:auth-core:1.0.0-SNAPSHOT
- 包根：com.linguangang.components.auth.core

## 1. 背景与目标

为任意 Java 业务系统提供"登录后的会话管理"能力：认证通过后签发 Opaque Token、
存储会话、请求校验、滑动续期、登出、踢人下线、多端会话管理。
组件不关心认证方式（密码/短信/扫码由业务系统实现 Authenticator SPI）。

## 2. 决策记录（SDD）

| 决策项 | 结论 | 理由 |
|---|---|---|
| 组件职责 | 完整登录门面（编排认证到会话全流程） | 方案 B，开箱即用 |
| Token 形态 | 迭代 1 仅 Opaque；迭代 2 增 JWT，配置切换 | 小步迭代，先跑通方法论 |
| 多端登录 | KICK_OUT 互踢 / COEXIST 共存，配置切换 | 决策 Q7=C |
| 续期策略 | 滑动续期：validate 成功即刷新 TTL | 决策 Q8=B |
| 会话维度 | userId + deviceType | 多端模式的数据结构基础 |

## 3. 模块结构（本次仅创建 auth 与 auth-core）


## 4. API 契约

### 4.1 AuthFacade（接口）

```java
public interface AuthFacade {
    LoginResult login(LoginRequest request);          // 编排：认证→互踢→签发→存储
    SessionInfo validate(String token);               // 校验 + 滑动续期，失败抛异常
    void logout(String token);                        // 幂等：token 不存在也正常返回
    int kickOut(String userId, String deviceType);    // 返回被踢会话数
    List<SessionInfo> listSessions(String userId);    // 仅返回有效会话
}
```

### 4.2 SPI 契约

```java
@FunctionalInterface
public interface Authenticator {
    Authentication authenticate(LoginRequest request); // 失败抛 LoginFailedException
}

public interface TokenStore {
    void save(Session session, Duration ttl);
    Optional<Session> find(String token);              // 不做过期语义判断，原样返回
    void renew(String token, Instant now, Duration ttl);            // 刷新 expireTime 与 lastAccessTime
    void remove(String token);
    void addTokenToUser(String userId, String token);  // 登录索引登记（幂等）
    void removeTokenFromUser(String userId, String token); // 索引清理（幂等）
    Set<String> findTokensByUser(String userId);
}

public interface TokenGenerator {
    String generate();   // 非空、URL 安全字符集、唯一、熵 >= 128bit
}
```

### 4.3 模型（全部使用 JDK17 record，不可变）

```java
record LoginRequest(Map<String, Object> credentials, String deviceType)
record Authentication(String userId, Map<String, Object> claims)  // claims 透传进会话
record LoginResult(String token, SessionInfo sessionInfo)
record Session(String token, String userId, String deviceType,
               Map<String, Object> claims,
               Instant loginTime, Instant lastAccessTime, Instant expireTime)
record SessionInfo(String token, String userId, String deviceType,
                   Instant loginTime, Instant lastAccessTime, Instant expireTime)
```

## 5. 存储数据结构（key 设计，迭代 3 的 Redis 同构）

| 键 | 结构 | 内容 | TTL |
|---|---|---|---|
| `auth:session:{token}` | 会话主键 | Session 全量数据 | 续期时刷新 |
| `auth:user-token:{userId}` | Set 索引 | 该用户全部 token | 不过期，随会话删除维护 |

互踢实现：门面经用户索引取 token 列表 → find 会话 → 匹配 deviceType 的会话删除。
（内存实现用 ConcurrentHashMap + newKeySet，TTL 靠 expireTime 惰性判断，不做后台清理线程）

## 6. 关键流程语义

- login：authenticate → 若 KICK_OUT：删同 userId+deviceType 旧会话及索引 → generate → save + 索引 → 返回
- validate：find → 空=InvalidTokenException → expireTime<now 则 remove+清索引后抛 TokenExpiredException
  → 否则 renew（expireTime=now+ttl，lastAccessTime=now）→ 返回 SessionInfo
- 被踢与登出的 token 统一表现为 InvalidTokenException（区分"被踢"提示留作后续演进）

## 7. 异常体系（扁平继承）

| 异常 | errorCode | 场景 |
|---|---|---|
| AuthException(RunTimeException 基类) | - | 携带 code + message |
| LoginFailedException | AUTH_001 | Authenticator 认证失败 |
| InvalidTokenException | AUTH_002 | token 不存在/非法/已登出/被踢 |
| TokenExpiredException | AUTH_003 | token 已过期 |

## 8. 配置模型

```java
record AuthProperties(Duration ttl, MultiLoginMode multiLoginMode)
enum MultiLoginMode { KICK_OUT, COEXIST }
// 默认值：ttl=30min，mode=COEXIST；DefaultAuthFacade 构造注入
// 构造参数：TokenStore, TokenGenerator, Authenticator, AuthProperties, Clock
```

Clock 必须可注入（java.time.Clock），否则过期/续期无法测试——TDD 关键前提。

## 9. TDD 测试用例清单（红→绿→重构依据）

TokenGeneratorTest：1.非空 2.仅含 [A-Za-z0-9_-] 3.1000 次无重复 4.长度>=32
MemoryTokenStoreTest：5.save 后 find 原样取回 6.不存在返回 empty 7.renew 更新时间字段
8.remove 后 find 为空且索引同步清理 9.索引 add/find/remove 幂等正确
DefaultAuthFacadeTest（内存 store + stub Authenticator + 注入 Clock）：
10.login 成功：token 非空、会话入库、SessionInfo 字段正确
11.认证失败：LoginFailedException 上抛且无会话产生
12.KICK_OUT：同用户同设备二次登录，旧 token 失效新 token 有效
13.COEXIST：同用户同设备二次登录，两 token 均有效
14.validate 滑动续期：expireTime 被刷新为 now+ttl
15.validate 过期 token：TokenExpiredException 且会话与索引被清理
16.validate 不存在 token：InvalidTokenException
17.logout 后 token 失效；重复 logout 幂等
18.kickOut 仅删匹配设备，返回数量，其他设备不受影响
19.listSessions 过滤过期会话
20.validate 后 lastAccessTime 更新

## 10. 非目标（本次明确不做）

JWT（迭代 2）、Redis 存储与 starter 自动装配（迭代 3）、refresh token、
鉴权注解与拦截器、密码加密、被踢/过期的区分提示、后台过期清理线程。

## 11. 文档落地要求（模块完成时执行）

- auth-core/README.md：功能介绍、快速上手代码示例、API 说明、
  技术选型章节（Opaque vs JWT 对比表）、数据结构说明、SPI 扩展指南
- 根 README.md：项目简介、模块索引表（auth-core 一行）、快速开始