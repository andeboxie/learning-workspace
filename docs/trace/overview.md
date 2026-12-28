# jeecg-boot 请求处理总图：四条链路合并

> 12-28 开卷产出（对照 4 份 trace 文档整理）。作为 12-29 项目收尾的基线文档。
> 覆盖链路：登录认证、菜单与权限、登录日志、用户列表分页。
> 验收：能不看本文档，闭卷说出每条链路的入口、Controller、核心 SQL、命中的表，以及 Shiro/Redis/框架封装点的位置。

## 一、总图（Mermaid）

```mermaid
flowchart TB
    subgraph FE[前端 Vue3]
        F1[登录页 点登录<br/>userStore.login<br/>store/modules/user.ts:174]
        F2[路由守卫 beforeEach<br/>permissionGuard.ts:39]
        F3[@AutoLog 标注的业务方法<br/>AOP 切面入口]
        F4[用户管理表格<br/>views/system/user]
    end

    subgraph SHIRO[Shiro 鉴权层]
        S1[anon 放行<br/>ShiroConfig.java:109]
        S2[jwt 过滤器<br/>ShiroConfig.java:204]
    end

    subgraph CTRL[后端 Controller]
        C1[LoginController.login<br/>POST /sys/login :86]
        C2[SysPermissionController<br/>getUserPermissionByToken<br/>GET /sys/permission/... :249]
        C3[SysUserController.queryPageList<br/>GET /sys/user/list :136]
        L0[baseCommonService.addLog<br/>两入口汇聚]
    end

    subgraph SVC[Service / Mapper]
        V1[sysUserService.getOne<br/>verifyLoginPassword<br/>userInfo / JwtUtil.sign]
        M1[SysUserMapper MP自动]
        V2[sysPermissionService.queryByUser<br/>getDynamicIndexByUserRole<br/>getPermissionJsonArray]
        M2[SysPermissionMapper.xml]
        V3[sysUserService.queryPageList<br/>this.page page,queryWrapper]
        M3[SysUserMapper BaseMapper]
        L1[BaseCommonServiceImpl.addLog]
        L2[baseCommonMapper.saveLog]
    end

    subgraph FW[框架封装点]
        FW1[@TableLogic 自动加 del_flag=0<br/>SysUser.java:126]
        FW2[分页拦截器 自动拼 COUNT+LIMIT<br/>MybatisPlusSaasConfig.java:91-136]
        FW3[QueryGenerator 自动生成 WHERE<br/>SysUserController.java:138]
        FW4[@PermissionData 追加数据权限<br/>SysUserController.java:136]
    end

    subgraph REDIS[(Redis)]
        R1[login_fail_times:username<br/>失败计数 TTL600s]
        R2[md5 checkKey+secret +captcha<br/>验证码 一次一用]
        R3[PREFIX_USER_TOKEN+token<br/>token 双写]
    end

    subgraph DB[(MySQL)]
        T1[(sys_user)]
        T2[(sys_permission)]
        T3[(sys_user_role / sys_role / sys_role_permission)]
        T4[(sys_depart_role_* 三件套)]
        T5[(sys_tenant_pack_* 三件套)]
        T6[(sys_role_index)]
        T7[(sys_log)]
    end

    F1 -->|POST /sys/login 密码AES| S1 --> C1
    F2 -->|GET /sys/permission/getUserPermissionByToken| S2 --> C2
    F4 -->|GET /sys/user/list pageNo/pageSize| S2 --> C3
    C1 -->|step7 手动调| L0
    F3 -->|AOP around| L0
    L0 --> L1 --> L2 --> T7

    C1 --> V1
    V1 -->|查用户| M1 --> FW1 --> T1
    V1 -->|校密码 加盐哈希| T1
    V1 -->|step1 失败锁定| R1
    V1 -->|step2 验证码| R2
    V1 -->|step5 生成token| R3
    C1 -.->|登录后拉信息| S2 -.->|GET /sys/user/getUserInfo| V1

    C2 --> V2
    V2 -->|queryByUser 三段UNION| M2 --> T2
    M2 --> T3
    M2 --> T4
    M2 --> T5
    V2 -->|首页配置| T6
    C2 -->|返回 menu/codeList| F2

    C3 --> FW3
    C3 --> FW4
    C3 --> V3
    V3 --> M3 --> FW2 --> T1
    FW2 -->|先 COUNT 后 LIMIT| T1
    V3 -->|消除N+1 批量补部门| T1
    C3 -->|无list权限 字段脱敏| F4
```

> 若 IDE 不渲染 Mermaid，直接看下面的 ASCII 总览和速查表，信息等价。

## 二、ASCII 总览（无渲染也可读）
前端触发                          Shiro          后端入口                     数据落点
─────────────────────────────────────────────────────────────────────────────────────
登录页点登录 ──POST /sys/login──► anon ──► LoginController.login:86 ──┬─ Redis: 失败计数/验证码/token
├─ SQL: SELECT * FROM sys_user
│        WHERE username=? AND del_flag=0  (@TableLogic)
└─ 加盐哈希校密码
└─ step7 addLog ──► INSERT sys_log
跳转首页 ──guard beforeEach──► jwt ──► SysPermissionController:249 ──┬─ SQL: queryByUser 三段UNION
(permissionGuard.ts:39)       (ShiroConfig:204)                       │   ① sys_role_permission 系
│   ② sys_depart_role_permission 系
│   ③ sys_tenant_pack_perms 系
├─ SQL: sys_role_index（首页兜底）
└─ 返回 menu/codeList ──► 前端动态注册路由
业务方法 @AutoLog ──AOP around──► (jwt) ──► AutoLogAspect ──► addLog ──► INSERT sys_log（同登录日志汇聚点）
用户表格 ──GET /sys/user/list──► jwt ──► SysUserController:136 ──┬─ @PermissionData 追加数据权限
(pageNo/pageSize)                                  ├─ QueryGenerator 自动拼 WHERE
├─ this.page ──► 拦截器自动跑 COUNT + LIMIT
│        SQL: SELECT COUNT(*)... / SELECT ... LIMIT ?,?
└─ 消除N+1 批量补部门；无list权限则字段脱敏

## 三、四条链路速查表

### 链路 1：登录认证

| 项 | 内容 | 锚点 |
|---|---|---|
| 前端入口 | 登录页点登录 → `userStore.login` → `loginApi` | `store/modules/user.ts:174`、`api/sys/user.ts:51` |
| 接口 | `POST /sys/login`，Shiro `anon` 放行 | `LoginController.java:86`、`ShiroConfig.java:109` |
| Service/Mapper | `sysUserService.getOne` → `SysUserMapper`（MP 自动）；`verifyLoginPassword`；`userInfo` | `SysUserServiceImpl.java:815-827`、`LoginController.java:509-583` |
| 核心 SQL | `SELECT * FROM sys_user WHERE username = ? AND del_flag = 0`（@TableLogic 自动加 del_flag） | `SysUser.java:126` |
| 取用户信息 SQL | `select * from sys_user where username = #{username} and del_flag = 0` | `SysUserMapper.xml:6-8` |
| 命中表 | `sys_user` | — |
| Redis 角色 | 失败计数 `login_fail_times:{username}`、验证码 realKey、token 双写 `PREFIX_USER_TOKEN + token` | `SysUserServiceImpl.java:830`、`LoginController.java:994` |
| 框架封装点 | @TableLogic 自动加 `del_flag = 0` | `SysUser.java:126` |
| 设计点 | 防用户枚举（先校密码再校状态）、加盐哈希、token 双写、验证码一次一用 | `LoginController.java:105-120` |

### 链路 2：菜单与权限

| 项 | 内容 | 锚点 |
|---|---|---|
| 前端入口 | 路由守卫 `beforeEach` → `permissionStore.buildRoutesAction`（BACK 模式）→ 拉接口 | `permissionGuard.ts:32/170`、`store/modules/permission.ts:138` |
| 接口 | `GET /sys/permission/getUserPermissionByToken`，Shiro `jwt`，无 @IgnoreAuth | `SysPermissionController.java:247/249` |
| Service/Mapper | `sysPermissionService.queryByUser` → `SysPermissionMapper.xml` | `SysPermissionMapper.xml:44-147` |
| 核心 SQL | `queryByUser` 三段 UNION（见下） | `SysPermissionMapper.xml:44-147` |
| 命中表 | `sys_permission`、`sys_user_role`、`sys_role`、`sys_role_permission`、`sys_depart_role_*`、`sys_tenant_pack_*`、`sys_role_index` | — |
| 返回字段 | `menu / auth / codeList / allAuth / dictVersion`，与前端消费一一对齐 | `SysPermissionController.java:330-344` |
| 框架封装点 | 首页兜底补菜单（无授权也补一条插到头部） | `SysPermissionController.java:267-289` |
| 设计点 | 菜单是三段 UNION 并集；codeList 与菜单树同一份数据两种投影；allAuth vs auth | `SysPermissionMapper.xml:69-143` |

三段 UNION 分别命中：
1. 角色权限：`sys_user_role` → `sys_role` → `sys_role_permission` → `sys_permission`
2. 部门角色权限：`sys_depart_role_user` → `sys_depart_role` → `sys_depart_role_permission` → `sys_permission`
3. 租户套餐权限：`sys_tenant_pack_user` → `sys_tenant_pack` → `sys_tenant_pack_perms` → `sys_permission`

### 链路 3：登录日志

| 项 | 内容 | 锚点 |
|---|---|---|
| 触发入口 1 | 登录成功手动调 `baseCommonService.addLog` | `LoginController.java:134` |
| 触发入口 2 | `@AutoLog` 注解切面 `AutoLogAspect.around` | `AutoLogAspect.java:65/121` |
| 汇聚点 | `BaseCommonServiceImpl.addLog`（两入口合一） | `BaseCommonServiceImpl.java:33-45 / 48-94` |
| Mapper/SQL | `baseCommonMapper.saveLog` → `INSERT INTO sys_log (...)` | `BaseCommonMapper.xml:6-26` |
| 命中表 | `sys_log`（登录日志 `log_type = 1`） | — |
| 设计点 | 同步直写 + try-catch 吞异常（JT-238），日志写失败不影响主业务；不走 MQ、无 @Async | `BaseCommonServiceImpl.java:38-44` |
| 注意 | @AutoLog 切面 `proceed()` 在前，业务抛异常则不写日志；登录失败日志是 Controller 显式调的，不依赖切面 | `AutoLogAspect.java:70-76` |

### 链路 4：用户列表分页

| 项 | 内容 | 锚点 |
|---|---|---|
| 前端入口 | 用户管理表格 / 选人组件 → `GET /sys/user/list`（带 pageNo/pageSize + 筛选） | `views/system/user/user.api.ts:6` |
| 接口 | `GET /sys/user/list`，`@RequiresPermissions`（功能权限）+ `@PermissionData`（数据权限） | `SysUserController.java:133-158` |
| Service/Mapper | `sysUserService.queryPageList` → `this.page(page, queryWrapper)` → `SysUserMapper`（BaseMapper） | `SysUserServiceImpl.java:148-208` |
| 核心 SQL | 拦截器自动跑两条：`SELECT COUNT(*) FROM (...) TOTAL` + `SELECT ... FROM sys_user WHERE ... LIMIT ?,?` | `MybatisPlusSaasConfig.java:91-136` |
| 命中表 | `sys_user`（@PermissionData 可追加关联部门条件） | — |
| 框架封装点 ① | 分页拦截器 `MultiDataSourcePaginationInnerInterceptor` 自动拼 COUNT + LIMIT（实时探测方言） | `MybatisPlusSaasConfig.java:114` |
| 框架封装点 ② | `QueryGenerator.initQueryWrapper` 把请求参数自动转 WHERE 条件 | `SysUserController.java:138` |
| 框架封装点 ③ | `@PermissionData` 按 `sys_permission_data_rule` 自动追加数据范围条件 | `SysUserController.java:136` |
| 性能优化 | 消除 N+1：批量补部门名（1 次批量 vs 循环 N 次） | `SysUserServiceImpl.java:210-226` |
| 安全点 | 无 `system:user:list` 权限 → 字段级脱敏（白名单机制，GHSA-8cj9-3528-wp9p） | `SysUserController.java:152-209` |

## 四、横切层汇总

### 4.1 Shiro 鉴权（哪些放行、哪些拦截）

| 接口 | 鉴权 | 位置 |
|---|---|---|
| `POST /sys/login` | `anon` 免鉴权 | `ShiroConfig.java:109` |
| `GET /sys/permission/getUserPermissionByToken` | `jwt`（从 Principal 取用户） | `ShiroConfig.java:204` |
| `GET /sys/user/list` | `jwt` + `@RequiresPermissions`（功能） + `@PermissionData`（数据） | `SysUserController.java:133-158` |
| 其余 `/**` | `jwt` 过滤器 | `ShiroConfig.java:204` |

### 4.2 Redis 在链路里的三个作用

| Key 模式 | 作用 | 链路 |
|---|---|---|
| `login_fail_times:{username}` | 登录失败计数，>5 锁 10 分钟（TTL 600s） | 登录 step1 |
| `md5(checkKey + secret) + captcha` | 图形验证码，校验通过即删（一次一用，60s 过期） | 登录 step2 |
| `PREFIX_USER_TOKEN + token` | token 双写，支撑主动失效/踢人/登出 | 登录 step5 |

### 4.3 三个核心框架封装点（「不写 SQL 也有 SQL」）

| 封装点 | 做了什么 | 体现位置 |
|---|---|---|
| `@TableLogic` | 实体字段标 `del_flag` 逻辑删除，MP 自动在所有查询追加 `del_flag = 0` | `SysUser.java:126` |
| 分页拦截器 | `this.page()` 实际跑两条 SQL：先 COUNT 设 total，再改写原 SQL 追加 LIMIT | `MybatisPlusSaasConfig.java:91-136` |
| `QueryGenerator` | `req.getParameterMap()` 自动匹配实体字段生成 WHERE，不用手写 `if` | `SysUserController.java:138` |
| `@PermissionData` | AOP 按角色数据规则自动追加数据范围 SQL 片段 | `SysUserController.java:136` |

### 4.4 默认配置先确认再怀疑（排错前提）

| 开关 | 默认值 | 位置 |
|---|---|---|
| `OPEN_SYSTEM_TENANT_CONTROL`（多租户） | `false`，租户过滤不生效 | `MybatisPlusSaasConfig.java:48` |
| 拦截器注册顺序 | 租户拦截器必须在分页拦截器之前 | `MybatisPlusSaasConfig.java:93` |
| 首页兜底 | 开启，无授权也补首页 | `SysPermissionController.java:267-289` |

## 五、排错索引（按现象 → 去哪条链路查）

| 现象 | 首先查的链路 | 关键抓手 |
|---|---|---|
| 登录一直转圈 / 报密码错 | 链路 1 登录 | 先定位 step1~step7 卡哪步；查 Redis 失败计数、验证码 realKey |
| 某用户菜单只剩首页 | 链路 2 菜单 | 跑 queryByUser 第一段拉平，看 menu_type 是否全是 2（按钮孤儿）；首页是兜底补的 |
| 某用户看不到应有数据 | 链路 4 分页 | 查 @PermissionData 数据规则（sys_permission_data_rule）；别先怀疑租户（默认关） |
| 列表 total=0 但 DB 有数据 | 链路 4 分页 | 开 SQL 日志盯 COUNT 那条的 WHERE；看 @PermissionData 追加了什么 |
| 分页不生效返回全部 | 链路 4 分页 | 查分页拦截器是否注册；Page 是否真传给 this.page |
| 登录成功跳首页 404 | 链路 2 菜单 | 查 sys_permission 首页记录的 component 字段，前端 transformObjToRoute 动态 import 失败 |
| 登录日志没写进 sys_log | 链路 3 日志 | 看 warn 日志（LogContent length）；确认走到 step7 或 @AutoLog |
| 按钮不显示 | 链路 2 菜单 | 查该按钮 menu_type=2 且 perms 配了值；codeList 是否含该编码；v-auth 判断 |

## 六、涉及的表一览

| 表 | 用途 | 出现链路 |
|---|---|---|
| `sys_user` | 用户主表 | 1、4 |
| `sys_permission` | 菜单/权限表（menu_type 0目录/1菜单/2按钮） | 2 |
| `sys_user_role` | 用户-角色关联 | 2 |
| `sys_role` | 角色 | 2 |
| `sys_role_permission` | 角色-菜单关联（列 permission_id） | 2 |
| `sys_depart_role_user` / `sys_depart_role` / `sys_depart_role_permission` | 部门角色三件套 | 2 第二段 UNION |
| `sys_tenant_pack_user` / `sys_tenant_pack` / `sys_tenant_pack_perms` | 租户套餐三件套 | 2 第三段 UNION |
| `sys_role_index` | 首页配置 | 2 |
| `sys_permission_data_rule` | 数据权限规则 | 4 @PermissionData |
| `sys_log` | 登录/操作日志 | 3 |

> 记忆口诀（易与 RuoYi 混淆）：**jeecg 用 permission 不用 menu，角色-菜单关联表是 sys_role_permission、列是 permission_id**。