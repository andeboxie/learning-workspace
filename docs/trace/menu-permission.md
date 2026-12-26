# jeecg-boot 登录后菜单与权限链路：路由守卫 → SQL

> 12-26 知识沉淀。来源：真实走读 `F:\project\jeecg-boot`。
> 验收：能闭卷说出「菜单来自哪张表、由谁触发拉取、核心 SQL 三段 UNION 分别是什么」，能解释 codeList 与 allAuth 的区别。

## 一、链路总览图
[前端] 登录成功 → 跳转首页
▼ 路由守卫 beforeEach 拦截（permissionGuard.ts:39）
│  isDynamicAddedRoute? 否（首次）
▼
permissionStore.buildRoutesAction()              store/modules/permission.ts:138
│  PermissionModeEnum.BACK（后台菜单模式）
▼
changePermissionCode() → getBackMenuAndPerms()   permission.ts:125 / api/sys/menu.ts:35
│  GET /sys/permission/getUserPermissionByToken
▼
[后端] SysPermissionController.getUserPermissionByToken()   SysPermissionController.java:249
│
├─ ① 取当前登录用户：SecurityUtils.getSubject().getPrincipal()（无 SQL）
├─ ② sysPermissionService.queryByUser(userId)  ── 核心 SQL（三段 UNION）
├─ ③ getDynamicIndexByUserRole()  ── 查 sys_role_index 首页配置
├─ ④ 无授权首页 → 补一条首页菜单插到列表头部
├─ ⑤ getPermissionJsonArray()  扁平列表 → 路由树 JSON（内存递归）
├─ ⑥ sysPermissionService.list(menuType=2)  ── 查全量按钮权限 allAuth
├─ ⑦ 拼 codeList = menuType=2 且 status=1 的 perms 集合（内存过滤）
└─ 返回 { menu, auth, codeList, allAuth, sysSafeMode, dictVersion }
▼
[前端] setPermCodeList(codeList)；menu → addSlashToRouteComponent → transformObjToRoute
→ transformRouteToMenu → setBackMenuList → flatMultiLevelRoutes
▼
permissionGuard.ts:176  routes.forEach(router.addRoute) → 动态注册路由

## 二、前端：触发时机与路由构建

### 1. 谁触发拉菜单？——路由守卫，不是登录接口

`/sys/login` 只返回 `{ token, userInfo, departs }`，**不返回菜单**。菜单是登录后跳首页时被路由守卫拦截才拉：

- 守卫入口 `createPermissionGuard`（`permissionGuard.ts:32`），注册在 `router.beforeEach`
- 关键判断（`permissionGuard.ts:170-181`）：
  - 已构建过（`getIsDynamicAddedRoute`）→ 直接放行
  - 首次 → `await buildRoutesAction()` → `router.addRoute` 动态注册 → 置标志位

菜单只拉一次；刷新页面重置 Pinia，重新拉一次。

### 2. 三种权限模式，jeecg 默认走 BACK

`buildRoutesAction`（`permission.ts:190-282`）是 switch：

| 模式 | 路由来源 |
|---|---|
| `ROLE` | 前端 `asyncRoutes` 按 `meta.roles` 过滤 |
| `ROUTE_MAPPING` | 前端 asyncRoutes + 角色过滤 |
| **`BACK`**（默认） | **后端返回的 menu**，完全由 `sys_permission` 表驱动 |

BACK 模式下（`permission.ts:214-281`）：
1. `changePermissionCode()` 调后端拿 `{ codeList, menu, auth, allAuth, dictVersion }`
2. `codeList` 存进 `permCodeList`（供 `v-auth` 按钮显隐）
3. `menu` → `addSlashToRouteComponent` → `transformObjToRoute`（**动态 import 组件**，把字符串 component 映射成真实 .vue）→ `transformRouteToMenu` → `setBackMenuList`
4. `flatMultiLevelRoutes`：多级路由拍平成二级
5. 最终路由 = `[404, ...后端菜单, ...前端静态路由]`

## 三、后端：getUserPermissionByToken 拆解

接口 `GET /sys/permission/getUserPermissionByToken`（`SysPermissionController.java:247`），**无 `@IgnoreAuth`**，走 Shiro jwt 过滤器，故直接从 `SecurityUtils.getSubject().getPrincipal()` 拿当前用户。

方法内 7 步（`:249-352`）：

| 步骤 | 代码 | 查什么 |
|---|---|---|
| ① 取用户 | `:253` | 无 SQL（Shiro 会话） |
| ② 查菜单权限 | `:257` `queryByUser(userId)` | **核心 SQL**（见下） |
| ③ 查首页配置 | `:262` `getDynamicIndexByUserRole` | `sys_role_index` 表 |
| ④ 补首页 | `:268-289` | 可能查/补 `sys_permission` |
| ⑤ 转路由树 | `:315` `getPermissionJsonArray` | 无 SQL（内存递归） |
| ⑥ 查全量按钮 | `:322-326` `list(query)` | `sys_permission`（menu_type=2） |
| ⑦ 拼 codeList | `:334-336` | 无 SQL（内存过滤） |

返回字段与前端消费**完全对齐**：

| 后端字段（`:330-344`） | 前端消费（`permission.ts:124-136`） | 用途 |
|---|---|---|
| `menu` | `routeList` | 动态路由树 |
| `auth` | `authList` | 用户拥有的按钮权限 |
| `codeList` | `permCodeList` | 权限编码，供 `v-auth` 显隐 |
| `allAuth` | `allAuthList` | 系统全量按钮配置 |
| `dictVersion` | `refreshDictItemsIfChanged` | 字典缓存比对（变化才重拉） |

## 四、核心 SQL：queryByUser（三段 UNION）

位于 `SysPermissionMapper.xml:44-147`。**这是整个菜单权限体系的命门**——一个用户能看到什么，全由这条 SQL 决定，按 `sort_no ASC` 排序。

### 第一段：角色权限（主）

```sql
SELECT p.* FROM sys_permission p
WHERE p.del_flag = 0
  AND ( p.id IN (
        SELECT DISTINCT a.permission_id
        FROM sys_role_permission a
        JOIN sys_role b ON a.role_id = b.id
        JOIN sys_user_role c ON c.role_id = b.id AND c.user_id = #{userId}
      )
      OR (p.url like '%:code' and p.url like '/online%' and p.hidden = 1)
      OR (p.url like '%:id'   and p.url like '/online%' and p.hidden = 1)
      OR p.url = '/online' )
```

关联链：`sys_user_role` → `sys_role` → `sys_role_permission` → `sys_permission`。
附带 3 个 online 低代码表单特殊路由（`:code`/`:id`/`/online`）无条件放行，因为是运行时动态生成页面，不在静态菜单授权里。

### 第二段：部门角色权限（UNION，`SysPermissionMapper.xml:80-110`）

```sql
SELECT p.* FROM sys_permission p
WHERE p.id IN (
    SELECT DISTINCT a.permission_id
    FROM sys_depart_role_permission a
    INNER JOIN sys_depart_role b ON a.role_id = b.id
    INNER JOIN sys_depart_role_user c ON c.drole_id = b.id AND c.user_id = #{userId}
) AND p.del_flag = 0
```

### 第三段：租户套餐权限（UNION，`SysPermissionMapper.xml:113-144`，low app）

```sql
SELECT p.* FROM sys_permission p
WHERE p.id IN (
    SELECT DISTINCT a.permission_id
    FROM sys_tenant_pack_perms a
    INNER JOIN sys_tenant_pack b ON a.pack_id = b.id AND b.STATUS = '1'
    INNER JOIN sys_tenant st ON st.id = b.tenant_id AND st.del_flag = 0
    INNER JOIN sys_tenant_pack_user c ON c.pack_id = b.id AND c.STATUS = '1' AND c.user_id = #{userId}
) AND p.del_flag = 0
```

### 多租户变体

开启多租户（`MybatisPlusSaasConfig.OPEN_SYSTEM_TENANT_CONTROL`，`SysPermissionServiceImpl.java:241`）时走 `queryByUserWithTenantId`（`SysPermissionMapper.xml:229`），结构一致，关联时额外加 `tenant_id` 过滤。

## 五、表关联关系
sys_user
├── sys_user_role ── sys_role ── sys_role_permission ──────────────┐
├── sys_depart_role_user ── sys_depart_role ── sys_depart_role_permission ──┤
└── sys_tenant_pack_user ── sys_tenant_pack ── sys_tenant_pack_perms ──────┘
│
▼
sys_permission（menu_type: 0目录 1菜单 2按钮）
│
▼
sys_role_index（首页配置，覆盖默认首页）

## 六、设计要点

1. **「用户能看到的菜单」是并集，不是单表查询**：角色权限 ∪ 部门角色权限 ∪ 租户套餐权限。排查「某用户少了菜单」时三段 UNION 都要核对，不能只看 `sys_role_permission`。

2. **codeList 与菜单树是同一份数据的两种投影**：都来自 `metaList`（`queryByUser` 结果）。`codeList` 是把 `menu_type=2`（按钮）且 `status=1` 的 `perms` 抽出——所以菜单里配了 `perms` 编码的按钮，前端才能用 `v-auth="'sys:user:add'"` 控制显隐。

3. **首页是兜底补进去的，不一定来自授权**：`SysPermissionController.java:268`，若用户授权菜单里没有首页，用 `sys_role_index` 配置（或默认首页）临时造一条插到 `metaList` 头部（`:288`）。这就是新用户即使没授权任何菜单，登录后也能看到首页的原因。

4. **allAuth 与 auth 的区别**：`auth` = 用户拥有的按钮权限；`allAuth` = 系统全部按钮配置。前端对比两者，判断「这个按钮是没授权给你，还是根本不存在」，用于渲染禁用态而非隐藏。

5. **动态路由只注册一次**：`isDynamicAddedRoute` 是会话级标志。退出登录必须 `resetState` 清掉，否则换账号登录会看到上一个人的菜单残留——动态路由方案的经典坑点。

## 七、排错抓手

遇到「某用户登录后菜单缺失/全无」，**先拉平核对，不要凭感觉往 sys_permission 插数据**：

```sql
-- 1. 确认该用户有没有角色
SELECT * FROM sys_user_role WHERE user_id = '?';

-- 2. 拉平该用户实际拥有的菜单（核心 SQL 直接跑，#{userId} 换真实 id）
SELECT p.id, p.name, p.parent_id, p.menu_type, p.perms, p.url, p.sort_no, p.status
FROM sys_permission p
WHERE p.del_flag = 0 AND p.id IN (
    SELECT DISTINCT a.permission_id FROM sys_role_permission a
    JOIN sys_role b ON a.role_id = b.id
    JOIN sys_user_role c ON c.role_id = b.id AND c.user_id = '?'
)
ORDER BY p.sort_no ASC;
```

看返回的 `menu_type` 分布：全是 2（按钮）没有 0/1（目录/菜单）→ 前端自然渲染不出菜单树；缺某条菜单 → 去 `sys_role_permission` 查该 role 是否关联了那条 permission 的 id。