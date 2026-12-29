# jeecg-boot 本地启动与验证指南

> 12-29 项目收尾产出。目标：新人照此文档能从零跑通「登录 → 菜单 → 用户列表 → 日志」四条链路（见 `docs/trace/overview.md`）。
> 所有路径、端口、配置均来自仓库真实文件，未编造。
> 仓库根目录：`F:\project\jeecg-boot`（gitee 浅克隆 main 分支）

## 一、前置依赖清单

启动前确保本机已就绪（缺一不可）：

| 依赖 | 版本要求 | 用途 | 验证命令 |
|---|---|---|---|
| JDK | 17+ | 后端运行 | `java -version` |
| Maven | 3.6+ | 后端构建 | `mvn -v` |
| MySQL | 5.7+ / 8.0 | 主数据库 | `mysql --version` |
| Redis | 5.0+ | 缓存（token/验证码/失败计数） | `redis-cli ping` 返回 PONG |
| Node.js | ^18 或 >=20 | 前端构建 | `node -v` |
| pnpm | 8+ | 前端包管理 | `pnpm -v` |

> 后端还依赖 Redisson（分布式锁）和 Quartz（定时任务表 QRTZ_*），但都用同一个 MySQL 库，无需额外中间件。xxl-job 默认关闭（`xxljob.enabled: false`），不用起。

## 二、数据库初始化

### 2.1 创建数据库

```sql
CREATE DATABASE `jeecg-boot` DEFAULT CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci;
```

### 2.2 导入基础表结构 + 初始数据

主 SQL 脚本位置：`F:\project\jeecg-boot\jeecg-boot\db\jeecgboot-mysql-5.7.sql`

PowerShell 执行（注意用文件重定向，不要用 `mysql -e "source ..."`，那会报 1064）：

```powershell
mysql -uroot -proot --default-character-set=utf8mb4 jeecg-boot < "F:\project\jeecg-boot\jeecg-boot\db\jeecgboot-mysql-5.7.sql"
```

> `--default-character-set=utf8mb4` 必须带，否则中文菜单名会乱码（你项目记忆里的三层字符集约定：存储 utf8mb4 + 连接层指定 + 显示层正确解码）。

### 2.3 Flyway 增量迁移（启动时自动执行）

`application-dev.yml:19-25` 已开启 Flyway：
- `enabled: true`
- `locations: classpath:flyway/sql/mysql` → 即 `jeecg-system-start/src/main/resources/flyway/sql/mysql/` 下的 `V*.sql`
- `clean-disabled: true`（生产必须 true，不会删库）

**首次启动后端时，Flyway 会自动执行这些增量脚本**，把库升级到当前版本（3.9.6）。无需手动跑。如果 Flyway 报错说校验失败，通常是基础脚本版本太旧，重新导入最新 `jeecgboot-mysql-5.7.sql` 即可。

### 2.4 验证数据库就绪

```sql
USE `jeecg-boot`;
SHOW TABLES LIKE 'sys_%';           -- 应看到 sys_user、sys_permission、sys_role 等
SELECT COUNT(*) FROM sys_user;       -- 应有默认 admin 账号
SELECT username FROM sys_user WHERE username = 'admin';
```

默认管理员账号：`admin / 123456`（密码是加盐哈希存储，不是明文）。

## 三、后端启动

### 3.1 启动类与模块

启动类：`F:\project\jeecg-boot\jeecg-boot\jeecg-module-system\jeecg-system-start\src\main\java\org\jeecg\JeecgSystemApplication.java`

这是**单体模式**启动入口（不是微服务的 `jeecg-system-cloud-start`）。四条链路的代码全在 `jeecg-system-start` + `jeecg-system-biz` 模块里。

### 3.2 核对配置（application-dev.yml）

启动前确认 `application-dev.yml` 里的关键项和你的环境一致：

| 配置项 | 默认值 | 位置 | 说明 |
|---|---|---|---|
| 端口 | `8080` | `:2` | context-path 是 `/jeecg-boot` |
| MySQL | `127.0.0.1:3306/jeecg-boot` root/root | `:147-149` | 密码改成你的 |
| Redis | `127.0.0.1:6379` 无密码 | `:158-161` | |
| Redisson | `127.0.0.1:6379` | `:396-400` | 和 Redis 同实例 |
| xxl-job | 关闭 | `:386` `enabled: false` | 不用起 xxl-job-admin |
| 验证码 | 开启 | `:284` `enableLoginCaptcha: true` | 登录要输验证码 |
| signatureSecret | `dd05f1c54d63749eda95f9fa6d49v442a` | `:288` | 前后端必须一致，前端已配同值 |

> 如果只想看 SQL 日志验证链路（排错演练场景二会用到），把 `:175` 的 `log-impl` 注释打开：`log-impl: org.apache.ibatis.logging.stdout.StdOutImpl`，重启后控制台会打印每条 SQL（含 COUNT 和 LIMIT）。

### 3.3 启动命令

在 `jeecg-system-start` 模块根目录（有 pom.xml 的地方）执行：

```powershell
cd F:\project\jeecg-boot\jeecg-boot\jeecg-module-system\jeecg-system-start
mvn spring-boot:run -Dspring-boot.run.profiles=dev
```

> 必须在有 pom.xml 的模块目录执行，否则 Maven 会报 MissingProjectException（你项目记忆里的教训）。
> 首次启动会下载依赖 + Flyway 执行迁移，较慢；看到 `Started JeecgSystemApplication` 即成功。

### 3.4 验证后端起来

```powershell
curl.exe "http://localhost:8080/jeecg-boot/sys/login"
```

能返回响应（即使是参数错误的报错 JSON）说明服务已起来。Druid 监控台：`http://localhost:8080/jeecg-boot/druid/`（账号 admin / 123456，见 `:110-112`）。

## 四、前端启动

### 4.1 安装依赖

```powershell
cd F:\project\jeecg-boot\jeecgboot-vue3
pnpm install
```

> Node 版本必须满足 `engines.node: ^18 || >=20`（package.json:193），低版本会装不上。

### 4.2 核对代理配置（.env.development）

`F:\project\jeecg-boot\jeecgboot-vue3\.env.development` 已配好：

| 变量 | 值 | 说明 |
|---|---|---|
| `VITE_GLOB_DOMAIN_URL` | `http://localhost:8080/jeecg-boot` | 后端直连地址 |
| `VITE_GLOB_API_URL` | `/jeecgboot` | 前端请求前缀，由 vite 代理转发 |
| `VITE_PROXY` | `[["/jeecgboot","http://localhost:8080/jeecg-boot"],...]` | 代理规则：`/jeecgboot` → 后端 |

所以前端请求 `/jeecgboot/sys/login` 会被代理到 `http://localhost:8080/jeecg-boot/sys/login`。**后端 context-path 是 `/jeecg-boot`，前端代理前缀是 `/jeecgboot`（无连字符）**——这个差异是代理规则处理的，不要手动改。

### 4.3 启动

```powershell
cd F:\project\jeecg-boot\jeecgboot-vue3
pnpm dev
```

启动后看终端输出的端口（jeecg 前端通常是 `3100`，与 `application-dev.yml:297` 的 `domainUrl.pc: http://localhost:3100` 对齐）。浏览器打开 `http://localhost:3100`。

> vite 配置改动（如改代理）需重启 dev server 才生效（你项目记忆里的教训）。

## 五、验证闭环：四条链路逐一跑通

启动完成后，按这个顺序验证，每条都对应 `docs/trace/overview.md` 里的一条链路。

### 链路 1：登录认证

1. 浏览器打开前端，用 `admin / 123456` + 图形验证码登录。
2. 登录成功 → 跳首页。
3. 验证 Redis 里有 token：
   ```powershell
   redis-cli keys "TOKEN*"
   ```
4. 验证 sys_log 写了登录日志（log_type=1）：
   ```sql
   SELECT id, log_type, log_content, create_time FROM sys_log WHERE log_type = 1 ORDER BY create_time DESC LIMIT 5;
   ```

### 链路 2：菜单与权限

1. 登录后看左侧菜单是否完整（admin 应看到系统管理、首页等全部菜单）。
2. F12 网络面板看 `GET /sys/permission/getUserPermissionByToken` 返回的 `menu` 数组是否非空、`codeList` 是否有值。
3. 验证三段 UNION 真实命中：
   ```sql
   -- admin 的角色拥有的菜单（第一段 UNION 的核心）
   SELECT p.name, p.menu_type, p.url
   FROM sys_permission p
   WHERE p.del_flag = 0 AND p.id IN (
       SELECT permission_id FROM sys_role_permission
       WHERE role_id IN (SELECT role_id FROM sys_user_role WHERE user_id = (SELECT id FROM sys_user WHERE username='admin'))
   )
   ORDER BY p.sort_no;
   ```
   应返回 menu_type 0/1/2 混合的完整菜单树。

### 链路 3：登录日志

1. 退出再登录一次（制造多条日志）。
2. 前端「系统管理 → 日志管理」或直接查库：
   ```sql
   SELECT log_type, log_content, username, create_time FROM sys_log ORDER BY create_time DESC LIMIT 10;
   ```
   应有登录成功（log_type=1）和其他操作日志（log_type=2）。
3. 验证日志写入不阻塞业务：故意停掉 MySQL（或把日志表改名）再操作，业务接口应仍正常返回（因为 addLog 有 try-catch 吞异常，见 `BaseCommonServiceImpl.java:38-44`）。

### 链路 4：用户列表分页

1. 前端「系统管理 → 用户管理」，看表格是否有数据、底部分页 total 是否正确。
2. 开 SQL 日志（application-dev.yml:175 打开 log-impl，重启后端），刷新页面，控制台应看到两条 SQL：
   - `SELECT COUNT(*) FROM (...) TOTAL`
   - `SELECT ... FROM sys_user WHERE ... LIMIT 0,10`
3. 验证 @PermissionData 数据权限：给 admin 正常应看到全部；新建一个受限角色测试「本部门」规则（对应排错演练场景二）。

## 六、常见卡点速查

| 现象 | 原因 | 解决 |
|---|---|---|
| 后端启动报数据库连接失败 | MySQL 没起 / 密码不对 / 库没建 | 先 `mysql -uroot -p` 能连；确认 CREATE DATABASE 执行了 |
| Flyway 启动报错校验失败 | 基础 SQL 版本旧，与 V* 增量脚本冲突 | 删库重建，重新导入最新 `jeecgboot-mysql-5.7.sql` |
| 后端起来但前端登录报 401 / 跨域 | 后端没起 / 代理没生效 / context-path 不对 | 确认 `curl http://localhost:8080/jeecg-boot/sys/login` 通；前端重启 dev（改了 .env 必须重启） |
| 登录一直转圈 | Redis 没起（token 写不进）或验证码 Redis key 过期 | `redis-cli ping` 确认 PONG；验证码 60s 过期，刷新页面重取 |
| 中文菜单乱码 | 导入 SQL 时没指定 utf8mb4 | 重新用 `--default-character-set=utf8mb4` 导入 |
| 前端端口不是 3100 | vite 端口被占用自动顺延 | 看终端实际输出的端口，改 `application-dev.yml:297` 的 domainUrl.pc 对齐（登录回调会用到） |
| mvn 命令报 MissingProjectException | 在错误目录执行了 Maven | cd 到 `jeecg-system-start`（有 pom.xml 的目录）再跑 |
| pnpm install 失败 | Node 版本不够 | 升级到 18+ 或 20+（package.json:193 要求） |

## 七、四条链路的文件锚点（排错时直接跳）

| 链路 | 入口 | 核心文件 | trace 文档 |
|---|---|---|---|
| 登录 | `POST /sys/login` | `LoginController.java:86` | `docs/trace/login.md` |
| 菜单权限 | `GET /sys/permission/getUserPermissionByToken` | `SysPermissionController.java:249` + `SysPermissionMapper.xml:44` | `docs/trace/menu-permission.md` |
| 登录日志 | `addLog` | `BaseCommonServiceImpl.java:33` + `BaseCommonMapper.xml:6` | `docs/trace/login-log.md` |
| 用户分页 | `GET /sys/user/list` | `SysUserController.java:136` + `SysUserServiceImpl.java:148` | `docs/trace/user-list-page.md` |
| 总图/排错索引 | — | — | `docs/trace/overview.md` |