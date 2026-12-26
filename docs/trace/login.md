
# jeecg-boot 用户登录链路：前端按钮 → 数据库 SQL

> 12-26 知识沉淀。来源：真实走读 `F:\project\jeecg-boot`（gitee 浅克隆 main 分支）。

> 验收：能闭卷画出登录链路图，说出每一步的代码位置（file:line）和命中的 SQL，能解释「防用户枚举」「加盐哈希」「token 双写」三个设计点。

## 一、链路总览图
[前端] 登录页点「登录」
│  userStore.login(params)                     store/modules/user.ts:174
▼
[前端] loginApi() → POST /sys/login              api/sys/user.ts:51 (Api.Login='/sys/login')
│  密码 AES 加密传输；Shiro 放行 anon
▼
[后端] LoginController.login()                    LoginController.java:86
│
├─ step1 失败次数锁定  ── Redis: login_fail_times:{username} (>5 锁10分钟)
├─ step2 图形验证码校验 ── Redis: md5(checkKey+secret)+captcha（校验通过即删）
├─ step3 查用户 + 校密码
│     ├─ sysUserService.getOne(username) → SQL: SELECT * FROM sys_user WHERE username=? AND del_flag=0
│     └─ verifyLoginPassword() → PasswordUtil.encrypt(username,pwd,salt) == sys_user.password
├─ step4 校验用户有效性（不存在/已注销/已冻结）
├─ step5 userInfo() 生成 token + 租户 + 部门 + 字典
├─ step6 清 Redis（验证码 / 失败计数）
└─ step7 记录登录日志 → sys_log 表
│
▼ 返回 { token, userInfo, departs, ... }
[前端] setToken → afterLoginAction → getUserInfoAction() → GET /sys/user/getUserInfo

## 二、后端逐步骤详解

入口：`POST /sys/login` → `LoginController.login()`（`LoginController.java:86-136`）。
该接口在 Shiro 中标记 `anon` 免鉴权（`ShiroConfig.java:109`），其余 `/**` 走 jwt 过滤器（`ShiroConfig.java:204`）。

| 步骤 | 代码位置 | 做什么 | 数据落点 |
|---|---|---|---|
| 入参解密 | `LoginController.java:91` | `AesEncryptUtil.resolvePassword()` 尝试 AES 解密，失败按明文 | — |
| step1 失败锁定 | `:95` → `isLoginFailOvertimes` → `SysUserServiceImpl.java:830` | 读 Redis `login_fail_times:{username}`，>5 拒绝 | Redis |
| step2 验证码 | `:100` → `validateCaptcha`（`:971`） | `md5(checkKey + signatureSecret) + 小写验证码` 拼 realKey 查 Redis；通过即删（一次一用） | Redis |
| step3 查用户 | `:107-109` | `sysUserService.getOne(queryWrapper)`，MP 自动生成 SQL | DB |
| step3 校密码 | `verifyLoginPassword`（`SysUserServiceImpl.java:815-827`） | 用户不存在也计失败次数；`PasswordUtil.encrypt(username,password,salt)` 与库密文比对 | DB（已查出对象）+ Redis 计数 |
| step4 有效性 | `checkUserIsEffective`（`SysUserServiceImpl.java:789-811`） | 判空 → delFlag=1 注销 → status 冻结 | 内存 |
| step5 生成会话 | `userInfo()`（`LoginController.java:509-583`） | `JwtUtil.sign()` → token 写 Redis；单点踢人；设租户；查部门；vue2 加载字典 | Redis + DB |
| step6 清理 | `LoginController.java:128-129` | 删验证码 realKey、删失败计数 | Redis |
| step7 日志 | `:132-134` | `baseCommonService.addLog` 写 `sys_log` | DB |

## 三、关键 SQL

### ① 登录主查询（MyBatis-Plus 自动生成，无手写 SQL）

触发：`sysUserService.getOne(queryWrapper)`（`LoginController.java:109`）。
因 `SysUser.delFlag` 标注 `@TableLogic`（`SysUser.java:126`），MP 自动追加逻辑删除条件：

```sql
SELECT * FROM sys_user WHERE username = ? AND del_flag = 0

```

> 这是「不写 SQL 也有 SQL」——MyBatis-Plus 按实体注解自动拼出。

### ② 获取用户信息（自定义 XML）

触发：登录成功后前端拉 `GET /sys/user/getUserInfo` → `sysUserService.getUserByName`（`SysUserServiceImpl.java:366`）→ `userMapper.getUserByName`。
SQL 在 `SysUserMapper.xml:6-8`：

```sql
select * from sys_user where username = #{username} and del_flag = 0

```

随后还查用户租户 ids：`userTenantMapper.getTenantIdsByUserId(sysUser.getId())`（`SysUserServiceImpl.java:370`）。

## 四、设计要点

1. **防用户枚举（GHSA-6mmg-j26w-hxfx）**：`LoginController.java:105-120` 注释明确——**先校密码再校用户状态**，用户不存在与密码错误统一提示「用户名或密码错误」并都计入失败次数。`verifyLoginPassword` 里 `sysUser == null` 也走 `addLoginFailOvertimes`（`SysUserServiceImpl.java:816-820`），避免通过响应差异枚举出有效用户名。

2. **加盐哈希而非明文**：`PasswordUtil.encrypt(username, password, salt)`，`sys_user.password` 存哈希；用户不存在时也照常算一次哈希，避免时序攻击。

3. **失败计数存 Redis 不存 DB**：`LOGIN_FAIL + username`，TTL 600 秒（10 分钟），>5 锁定。高频写、短期有效，放 Redis 比 DB 合适。

4. **token 双写**：JWT 本身无状态，但把 token 同时存进 Redis（`PREFIX_USER_TOKEN + token`）并设过期，用于**主动失效/踢人/登出**——纯 JWT 做不到服务端主动作废，Redis 这层是「有状态补强」。

5. **验证码一次一用**：`validateCaptcha` 校验通过后立刻 `redisUtil.del(realKey)`（`LoginController.java:994`），防同一验证码被反复撞库。

## 五、排错抓手

登录失败时先定位卡在哪一步：

- 「失败次数过多」→ 查 Redis `login_fail_times:{username}` 是否残留（`redisUtil.del` 清掉）

- 「验证码错误」→ 核对前端传的 `checkKey` + 后端 `signatureSecret` 是否一致；Redis 里 realKey 是否过期（60s）

- 「用户名或密码错误」→ 直接跑 `select * from sys_user where username='?' and del_flag=0`，确认用户存在且 `salt`/`password` 字段正常

- 登录成功但拿不到信息 → 查 `GET /sys/user/getUserInfo` 是否 401（token 没带 / Shiro jwt 过滤器拦截）
