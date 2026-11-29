# auth-core 迭代 1 实施计划（Opaque Token · TDD 手工编码版）

> 执行方式：所有实现代码由学习者手工编写。每完成一个"红→绿"循环，与指导者确认后再进入下一任务。

**目标**：交付 auth-core 模块——登录签发、校验续期、登出、踢人、多端会话管理（内存存储版）。
**架构**：AuthFacade 门面编排三个 SPI（Authenticator/TokenStore/TokenGenerator），默认实现为内存存储 + SecureRandom。
**技术栈**：JDK 17 record / JUnit 5 / AssertJ / SLF4J（声明但不使用）。
**测试映射**：规格第 9 节用例 1~20 → 测试方法 19 个（用例 20 并入用例 14 的断言）。

---

### Task 1：模块骨架（父 POM → auth → auth-core）

**Files**：Modify 根 `pom.xml`；Create `auth/pom.xml`、`auth/auth-core/pom.xml`

- [ ] 1.1 根 pom.xml 的 `<modules>` 中追加一行 `<module>auth</module>`
- [ ] 1.2 创建 auth/pom.xml（聚合 POM，packaging=pom）：

```xml
<?xml version="1.0" encoding="UTF-8"?>
<project xmlns="http://maven.apache.org/POM/4.0.0"
         xmlns:xsi="http://www.w3.org/2001/XMLSchema-instance"
         xsi:schemaLocation="http://maven.apache.org/POM/4.0.0 http://maven.apache.org/xsd/maven-4.0.0.xsd">
    <modelVersion>4.0.0</modelVersion>

    <parent>
        <groupId>com.linguangang.components</groupId>
        <artifactId>java-components</artifactId>
        <version>1.0.0-SNAPSHOT</version>
    </parent>

    <artifactId>auth</artifactId>
    <packaging>pom</packaging>
    <name>auth</name>
    <description>登录会话组件聚合模块</description>

    <modules>
        <module>auth-core</module>
    </modules>
</project>
```

- [ ] 1.3 创建 auth/auth-core/pom.xml：

```xml
<?xml version="1.0" encoding="UTF-8"?>
<project xmlns="http://maven.apache.org/POM/4.0.0"
         xmlns:xsi="http://www.w3.org/2001/XMLSchema-instance"
         xsi:schemaLocation="http://maven.apache.org/POM/4.0.0 http://maven.apache.org/xsd/maven-4.0.0.xsd">
    <modelVersion>4.0.0</modelVersion>

    <parent>
        <groupId>com.linguangang.components</groupId>
        <artifactId>auth</artifactId>
        <version>1.0.0-SNAPSHOT</version>
    </parent>

    <artifactId>auth-core</artifactId>
    <packaging>jar</packaging>
    <name>auth-core</name>
    <description>登录会话组件核心：纯 Java 实现，禁止依赖 Spring</description>

    <dependencies>
        <dependency>
            <groupId>org.slf4j</groupId>
            <artifactId>slf4j-api</artifactId>
        </dependency>
        <dependency>
            <groupId>org.junit.jupiter</groupId>
            <artifactId>junit-jupiter</artifactId>
            <scope>test</scope>
        </dependency>
        <dependency>
            <groupId>org.assertj</groupId>
            <artifactId>assertj-core</artifactId>
            <scope>test</scope>
        </dependency>
    </dependencies>
</project>
```

注意：所有依赖不写版本号（由父 POM dependencyManagement 管理）。
- [ ] 1.4 根目录执行 `mvn validate` → BUILD SUCCESS
- [ ] 1.5 提交（若目录尚未 `git init`，先初始化；不使用 git 可跳过提交步骤）：`git add . && git commit -m "chore: 搭建 auth 模块骨架"`

### Task 2：TDD 循环 1 —— TokenGenerator

**Files**：Create `auth/auth-core/src/test/java/com/linguangang/components/auth/core/TokenGeneratorTest.java`；Create `TokenGenerator.java`、`SecureRandomTokenGenerator.java`

- [ ] 2.1 先写测试（红）：

```java
package com.linguangang.components.auth.core;

import org.junit.jupiter.api.Test;
import java.util.HashSet;
import java.util.Set;
import static org.assertj.core.api.Assertions.assertThat;

class TokenGeneratorTest {
    private final TokenGenerator generator = new SecureRandomTokenGenerator();

    @Test
    void 生成的token不应为空() {
        assertThat(generator.generate()).isNotBlank();
    }

    @Test
    void 生成的token应只含URL安全字符() {
        assertThat(generator.generate()).matches("[A-Za-z0-9_-]+");
    }

    @Test
    void 一千次生成不应重复() {
        Set<String> tokens = new HashSet<>();
        for (int i = 0; i < 1000; i++) {
            tokens.add(generator.generate());
        }
        assertThat(tokens).hasSize(1000);
    }

    @Test
    void 生成的token长度应不低于32() {
        assertThat(generator.generate().length()).isGreaterThanOrEqualTo(32);
    }
}
```

- [ ] 2.2 `mvn test -pl auth/auth-core` → 编译失败（类不存在）＝ RED 确认
- [ ] 2.3 手工实现（提示，不看答案自己写）：接口 `String generate()`；实现类用 `SecureRandom` 生成 32 字节随机数，`Base64.getUrlEncoder().withoutPadding()` 编码
- [ ] 2.4 `mvn test -pl auth/auth-core` → 4 个测试全绿
- [ ] 2.5 提交：`git commit -am "feat(auth-core): TokenGenerator 及安全随机实现"`

> 思考题（写完实现后回答自己）：32 字节为什么对应 43 个字符？熵是多少 bit？

### Task 3：模型与异常骨架（非 TDD：纯数据载体）

**Files**：Create `model/` 5 个 record、`config/AuthProperties.java`、`config/MultiLoginMode.java`、`exception/` 4 个类

- [ ] 3.1 按规格 4.3/7/8 创建（签名必须逐字一致）：

```java
// model/LoginRequest.java
public record LoginRequest(Map<String, Object> credentials, String deviceType) {}

// model/Authentication.java
public record Authentication(String userId, Map<String, Object> claims) {}

// model/LoginResult.java
public record LoginResult(String token, SessionInfo sessionInfo) {}

// model/Session.java
public record Session(String token, String userId, String deviceType,
                      Map<String, Object> claims,
                      Instant loginTime, Instant lastAccessTime, Instant expireTime) {}

// model/SessionInfo.java（含从 Session 转换的工厂方法）
public record SessionInfo(String token, String userId, String deviceType,
                          Instant loginTime, Instant lastAccessTime, Instant expireTime) {
    public static SessionInfo from(Session s) {
        return new SessionInfo(s.token(), s.userId(), s.deviceType(),
                s.loginTime(), s.lastAccessTime(), s.expireTime());
    }
}

// config/MultiLoginMode.java
public enum MultiLoginMode { KICK_OUT, COEXIST }

// config/AuthProperties.java
public record AuthProperties(Duration ttl, MultiLoginMode multiLoginMode) {
    public static AuthProperties defaults() {
        return new AuthProperties(Duration.ofMinutes(30), MultiLoginMode.COEXIST);
    }
}

// exception/AuthException.java
public class AuthException extends RuntimeException {
    private final String errorCode;
    public AuthException(String errorCode, String message) {
        super(message);
        this.errorCode = errorCode;
    }
    public String getErrorCode() { return errorCode; }
}

// exception/LoginFailedException.java   AUTH_001
// exception/InvalidTokenException.java  AUTH_002（无参构造）
// exception/TokenExpiredException.java  AUTH_003（无参构造）
```

- [ ] 3.2 `mvn compile -pl auth/auth-core` → SUCCESS；提交 `feat(auth-core): 领域模型与异常体系`
- [ ] 3.3 Authenticator、TokenStore、TokenGenerator 三个 SPI 接口此时不建（严格 TDD：等测试逼出来）

### Task 4：TDD 循环 2 —— TokenStore SPI + 内存实现

**Files**：Create `MemoryTokenStoreTest.java`、`TokenStore.java`、`MemoryTokenStore.java`

- [ ] 4.1 先写测试（用例 5~9）：

```java
package com.linguangang.components.auth.core;

import com.linguangang.components.auth.core.model.Session;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import java.time.Duration;
import java.time.Instant;
import java.util.Map;
import static org.assertj.core.api.Assertions.assertThat;

class MemoryTokenStoreTest {
    private static final Instant NOW = Instant.parse("2026-11-28T10:00:00Z");
    private static final Duration TTL = Duration.ofMinutes(30);
    private MemoryTokenStore store;

    @BeforeEach
    void setUp() {
        store = new MemoryTokenStore();
    }

    private Session session(String token, String userId, String deviceType) {
        return new Session(token, userId, deviceType, Map.of(), NOW, NOW, NOW.plus(TTL));
    }

    @Test
    void save后find应原样取回() {
        Session s = session("t1", "user-1", "pc");
        store.save(s, TTL);
        assertThat(store.find("t1")).contains(s);
    }

    @Test
    void find不存在的token应返回empty() {
        assertThat(store.find("nope")).isEmpty();
    }

    @Test
    void renew应刷新时间字段() {
        store.save(session("t1", "user-1", "pc"), TTL);
        Instant renewAt = NOW.plus(Duration.ofMinutes(10));
        store.renew("t1", renewAt, TTL);
        Session renewed = store.find("t1").orElseThrow();
        assertThat(renewed.lastAccessTime()).isEqualTo(renewAt);
        assertThat(renewed.expireTime()).isEqualTo(renewAt.plus(TTL));
    }

    @Test
    void remove应删除会话并同步清理索引() {
        store.save(session("t1", "user-1", "pc"), TTL);
        store.remove("t1");
        assertThat(store.find("t1")).isEmpty();
        assertThat(store.findTokensByUser("user-1")).isEmpty();
    }

    @Test
    void 用户索引的登记查询清理应正确且幂等() {
        store.save(session("t1", "user-1", "pc"), TTL);
        store.save(session("t2", "user-1", "app"), TTL);
        assertThat(store.findTokensByUser("user-1")).containsExactlyInAnyOrder("t1", "t2");
        store.removeTokenFromUser("user-1", "t1");
        assertThat(store.findTokensByUser("user-1")).containsExactly("t2");
        store.removeTokenFromUser("user-1", "t1");
        assertThat(store.findTokensByUser("user-1")).containsExactly("t2");
    }
}
```

- [ ] 4.2 `mvn test -pl auth/auth-core` → RED
- [ ] 4.3 手工实现（结构提示）：两个 `ConcurrentHashMap`（会话表 + 用户索引表，索引用 `newKeySet()`）；save 时同步登记索引；remove 时若会话存在必须同步清索引且 token 不存在时为无操作；renew 用 `computeIfPresent` 重建 record（record 不可变，只能整体替换）；`findTokensByUser` 返回副本（`Set.copyOf`），空时返回 `Set.of()`
- [ ] 4.4 全绿；提交 `feat(auth-core): TokenStore SPI 与内存实现`

### Task 5：TDD 循环 3 —— DefaultAuthFacade（分 A/B/C/D 四个子循环）

**Files**：Create `DefaultAuthFacadeTest.java`、`Authenticator.java`、`DefaultAuthFacade.java`

- [ ] 5.1 先建测试骨架（含可推进的时钟替身——这是所有时间断言的根基）：

```java
package com.linguangang.components.auth.core;

import com.linguangang.components.auth.core.config.AuthProperties;
import com.linguangang.components.auth.core.config.MultiLoginMode;
import com.linguangang.components.auth.core.exception.InvalidTokenException;
import com.linguangang.components.auth.core.exception.LoginFailedException;
import com.linguangang.components.auth.core.exception.TokenExpiredException;
import com.linguangang.components.auth.core.model.Authentication;
import com.linguangang.components.auth.core.model.LoginRequest;
import com.linguangang.components.auth.core.model.LoginResult;
import com.linguangang.components.auth.core.model.SessionInfo;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneId;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Map;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class DefaultAuthFacadeTest {
    private static final Instant NOW = Instant.parse("2026-11-28T10:00:00Z");
    private static final Duration TTL = Duration.ofMinutes(30);
    private MemoryTokenStore store;
    private MutableClock clock;

    // 可推进的时钟替身：测试中用 clock.advanceTo() 控制"当前时间"
    static final class MutableClock extends Clock {
        private Instant now = NOW;
        void advanceTo(Instant instant) { this.now = instant; }
        @Override public Instant instant() { return now; }
        @Override public ZoneId getZone() { return ZoneOffset.UTC; }
        @Override public Clock withZone(ZoneId zone) { return this; }
    }

    @BeforeEach
    void setUp() {
        store = new MemoryTokenStore();
        clock = new MutableClock();
    }

    private DefaultAuthFacade facade(MultiLoginMode mode) {
        return new DefaultAuthFacade(store, new SecureRandomTokenGenerator(),
                req -> new Authentication((String) req.credentials().get("userId"), Map.of("role", "admin")),
                new AuthProperties(TTL, mode), clock);
    }

    private LoginRequest login(String userId, String device) {
        return new LoginRequest(Map.of("userId", userId), device);
    }
    // ↑ 用例 10~20 的测试方法在子循环 A/B/C/D 中逐批补齐
}
```

- [ ] 5.2 子循环 A（用例 10、11）：login 成功（token 非空、入库、SessionInfo 六字段全对上，claims 含 role=admin）+ 认证失败抛 LoginFailedException 且不产生任何会话索引。写测试 → RED → 实现门面 login 编排（规格第 6 节）→ GREEN → 提交
- [ ] 5.3 子循环 B（用例 12、13）：KICK_OUT 下同用户同设备二次登录旧 token 失效新 token 有效；COEXIST 下两 token 均有效。互踢发生在生成新 token 之前。写测试 → RED → 补互踢分支 → GREEN → 提交
- [ ] 5.4 子循环 C（用例 14+20、15、16）：validate 滑动续期（advanceTo +10 分钟后 expireTime=+40 分钟、lastAccessTime=+10 分钟）；过期 token 抛 TokenExpiredException 且会话与索引被清理；不存在 token 抛 InvalidTokenException。写测试 → RED → 实现 validate → GREEN → 提交
- [ ] 5.5 子循环 D（用例 17、18、19）：logout 后失效且重复 logout 幂等（assertThatCode 不抛异常）；kickOut 只删目标设备且返回 1；listSessions 过滤已过期会话。写测试 → RED → 实现三个方法 → GREEN → 提交
- [ ] 5.6 实现提示：validate 过期判断用 `expireTime.isBefore(now)`；续期后重新从 store 取最新会话转 SessionInfo（单一数据源）；logout 直接调 store.remove（其幂等性由 Task 4 保证）；kickOut 遍历用户索引副本，仅 deviceType 匹配的 remove 并计数；listSessions 只过滤不删除（惰性淘汰）

### Task 6：文档落地

- [ ] 6.1 `auth/auth-core/README.md` 章节：一、组件简介 二、术语表（对 SPI、Opaque Token、滑动续期、SPI 与 API 的区别、record、Clock 注入等专业名词给出通俗解释）三、快速上手（依赖坐标 + 最小示例代码）四、API 参考（AuthFacade 五方法表 + 三个 SPI）五、技术选型（移植 Opaque vs JWT 对比表 + 迭代 1 只做 Opaque 的理由）六、数据结构（两张表的 key 设计 + Clock 注入设计）七、SPI 扩展指南（内存换 Redis 的迁移路径）八、异常码表。之后模块 README 均遵循"术语表置前"的惯例
- [ ] 6.2 根 `README.md` 章节：一、项目定位 二、模块索引表（模块名/artifactId/一句话简介/文档链接）三、快速开始 四、构建命令（mvn clean test 等）五、文档索引（docs/auth/ 目录说明）
- [ ] 6.3 提交 `docs(auth): auth-core 与项目总览文档`

### Task 7：整体验收

- [ ] 7.1 根目录 `mvn clean package` → 全部 19 个测试方法通过、BUILD SUCCESS
- [ ] 7.2 对照规格第 9 节逐条勾验用例 1~20；对照第 4 节核对 API 签名零偏差
- [ ] 7.3 core 纪律自检：`src/main/java` 全局搜索 `org.springframework` → 零命中