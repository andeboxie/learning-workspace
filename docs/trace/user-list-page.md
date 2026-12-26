# jeecg-boot 用户列表分页链路：前端表格 → 分页 SQL

> 12-26 知识沉淀。来源：真实走读 `F:\project\jeecg-boot`。
> 验收：能闭卷画出分页链路，说清「LIMIT 是谁拼的、count 是谁查的、请求参数怎么变成 WHERE 条件的」三个框架封装点。

## 一、链路总览图
[前端] 用户管理表格 / 选人组件
│  user.api.ts: list = '/sys/user/list'   (GET, 带 pageNo/pageSize + 筛选参数)
▼
[后端] SysUserController.queryPageList()     SysUserController.java:136
│  @PermissionData(pageComponent="system/UserList")   ← 框架封装点③：数据权限注解
│  @RequiresPermissions({"system:user:list","system:user:select"}, OR)
│
├─ QueryGenerator.initQueryWrapper(user, req.getParameterMap())   ← 框架封装点②
│     自动把请求参数（username/realname/status...）转成 QueryWrapper 条件
├─ 多租户隔离（若开启）：queryWrapper.in("id", 该租户用户ids)
▼
[Service] SysUserServiceImpl.queryPageList()  SysUserServiceImpl.java:148
│  补充条件：departId / code / status / 排除外部账号 / orderBy
▼
Page <sysuser> page = new Page<>(pageNo, pageSize);
IPage <sysuser> pageList = this.page(page, queryWrapper);      ← 框架封装点①：分页入口
│
│  ── MyBatis-Plus 分页拦截器拦截 ──
▼
[拦截器] MultiDataSourcePaginationInnerInterceptor.beforeQuery()   ← 框架封装点①核心
│  1. 探测当前连接数据库方言（MySQL / SQL Server ...）
│  2. SQL Server 先做 ORDER BY 去重（error 169）
│  3. 父类 PaginationInnerInterceptor：
│       a. 先执行 COUNT 查询 → 设置 page.total
│       b. 改写原 SQL 追加 LIMIT / ROW_NUMBER 分页
▼
[Mapper] SysUserMapper（BaseMapper 继承）→ 执行两条 SQL
│  a. SELECT COUNT(*) FROM ( SELECT ... FROM sys_user WHERE ... ) TOTAL
│  b. SELECT ... FROM sys_user WHERE ... ORDER BY ... LIMIT ?, ?
▼
[Service] 批量补部门名（消除 N+1）→ 返回 IPage <sysuser> ▼
[Controller] 无列表权限 → 字段级脱敏（GHSA-8cj9-3528-wp9p）→ 返回 Result <ipage/> </sysuser> </sysuser> </sysuser>

## 二、前端：表格 → 接口

用户管理页面用的是 `views/system/user/user.api.ts`：

```ts
// user.api.ts:6
enum Api {
  listNoCareTenant = '/sys/user/listAll',
  list = '/sys/user/list',
}
```

通用选人组件走 `api/common/api.ts:44` 的 `getUserList`（同样指向 `/sys/user/list`，强制带 `status:'1'`）。前端表格传参：`pageNo`、`pageSize` 加上筛选字段（username、realname、departId 等），全部走 query string。

## 三、后端 Controller（SysUserController.java:133-158）

```java
@PermissionData(pageComponent = "system/UserList")              // ③ 数据权限注解
@RequiresPermissions(value = {"system:user:list", "system:user:select"}, logical = Logical.OR)
@RequestMapping(value = "/list", method = RequestMethod.GET)
public Result<IPage<SysUser>> queryPageList(SysUser user,
        @RequestParam(name="pageNo", defaultValue="1") Integer pageNo,
        @RequestParam(name="pageSize", defaultValue="10") Integer pageSize,
        HttpServletRequest req) {
    // ② QueryGenerator：请求参数 → QueryWrapper 条件（不用手写）
    QueryWrapper<SysUser> queryWrapper = QueryGenerator.initQueryWrapper(user, req.getParameterMap());
    // 多租户隔离（默认关闭，OPEN_SYSTEM_TENANT_CONTROL=false）
    ...
    Result<IPage<SysUser>> result = sysUserService.queryPageList(req, queryWrapper, pageSize, pageNo);
    // 无列表查看权限 → 字段级脱敏（白名单机制，GHSA-8cj9-3528-wp9p）
    if (!hasUserListAuth() && null != result.getResult()) {
        desensitizeUserContact(result.getResult());
    }
    return result;
}
```

两个注解值得记：
- **`@RequiresPermissions`**（Shiro）：功能级权限校验，OR 表示有任一权限码即可。没有的话请求直接被拒，不会进方法体。
- **`@PermissionData`**（jeecg 自定义）：数据权限注解，AOP 拦截后根据当前用户的角色/部门数据权限规则，自动往 SQL 追加数据范围条件（如「只能看本部门用户」）。这是「功能权限 + 数据权限」双层控制。

## 四、Service：分页入口（SysUserServiceImpl.java:148-208）

```java
public Result<IPage<SysUser>> queryPageList(HttpServletRequest req, QueryWrapper<SysUser> queryWrapper,
                                            Integer pageSize, Integer pageNo) {
    // 补充业务条件：按部门查 / 按 userIds 查 / 按 status 查 / 排除外部账号
    ...
    queryWrapper.orderByAsc("sort");
    queryWrapper.orderByDesc("create_time");

    // ★ 框架封装点①：分页就这两行
    Page<SysUser> page = new Page<SysUser>(pageNo, pageSize);
    IPage<SysUser> pageList = this.page(page, queryWrapper);   // IService.page()

    // 批量补关联数据（消除 N+1：1 次批量查部门名，而不是循环每条查）
    List<String> userIds = pageList.getRecords().stream().map(SysUser::getId).collect(...);
    ...
    return Result.OK(pageList);
}
```

`this.page(page, queryWrapper)` 是 MyBatis-Plus `IService` 提供的方法，内部调 `BaseMapper.selectPage`。**注意：这里完全没写 LIMIT，也没写 COUNT**——全靠分页拦截器在 SQL 执行前改写。

## 五、框架封装点①：分页拦截器如何自动拼 LIMIT

### 5.1 拦截器注册（MybatisPlusSaasConfig.java:91-136）

```java
@Bean
public MybatisPlusInterceptor mybatisPlusInterceptor() {
    MybatisPlusInterceptor interceptor = new MybatisPlusInterceptor();
    interceptor.addInnerInterceptor(new TenantLineInnerInterceptor(...));   // 租户隔离
    interceptor.addInnerInterceptor(dynamicTableNameInnerInterceptor());    // 动态表名
    interceptor.addInnerInterceptor(new MultiDataSourcePaginationInnerInterceptor()); // ★ 分页
    interceptor.addInnerInterceptor(new OptimisticLockerInnerInterceptor()); // 乐观锁
    return interceptor;
}
```

注册顺序有讲究：**租户拦截器必须在分页拦截器之前**（`:93` 注释「先 add Tenant 再 add Pagination」），否则分页改写后的 SQL 再插租户条件会出错。

### 5.2 自定义分页拦截器（MultiDataSourcePaginationInnerInterceptor.java）

继承自 MP 的 `PaginationInnerInterceptor`，做了两件事：

1. **`findIDialect(executor)`**：按当前连接**实时探测**数据库方言（`JdbcUtils.getDbType`），不同数据源各自用对的分页语法。原生 `PaginationInnerInterceptor` 一旦固定 DbType 就缓存，主库 MySQL / 从库 SQL Server 混用会用错方言。SQL Server 统一映射为 `SQL_SERVER2005`（ROW_NUMBER 分页），兼容旧版。

2. **`beforeQuery`**：仅当探测到 SQL Server 时，对 ORDER BY 去重（解决 `QueryGenerator` + 手动 `orderBy` 叠加导致重复列、SQL Server 报 error 169 的问题）。MySQL 跳过解析，省开销。

### 5.3 分页改写的真实过程（PaginationInnerInterceptor 内部）

当 `this.page()` 触发查询时，拦截器在 `beforeQuery` 阶段：

**第一步：执行 COUNT 查询算总数**
```sql
SELECT COUNT(*) FROM (
    SELECT id, username, realname, ... FROM sys_user
    WHERE del_flag = 0 AND username LIKE ? AND status = ?
    ORDER BY sort ASC, create_time DESC
) TOTAL
```
把结果设进 `page.setTotal(total)`。可通过 `page.setSearchCount(false)` 关掉（大表优化）。

**第二步：改写原 SQL 追加分页子句**

- MySQL 方言：原 SQL 末尾加 `LIMIT #{offset}, #{size}`，其中 `offset = (pageNo - 1) * pageSize`
  ```sql
  SELECT id, username, ... FROM sys_user
  WHERE del_flag = 0 AND username LIKE ? AND status = ?
  ORDER BY sort ASC, create_time DESC
  LIMIT 0, 10
  ```
- SQL Server 2005 方言：用 ROW_NUMBER 包一层
  ```sql
  SELECT * FROM (
    SELECT TEMP.*, ROW_NUMBER() OVER (ORDER BY sort ASC, create_time DESC) AS ROW_ID
    FROM ( SELECT ... FROM sys_user WHERE ... ) TEMP
  ) TOTAL
  WHERE ROW_ID BETWEEN 1 AND 10
  ```

**所以你在代码里只写了 `this.page(page, queryWrapper)`，实际跑了两条 SQL**：一条 count、一条带 limit 的数据查询。这就是「不写 SQL 也有分页」的原理。

## 六、框架封装点②：QueryGenerator 自动生成查询条件

`QueryGenerator.initQueryWrapper(user, req.getParameterMap())`（`SysUserController.java:138`）是 jeecg 封装的工具：

- 它把前端传来的所有请求参数（`req.getParameterMap()`）和实体 `user` 的字段做匹配
- 按字段上的 `@Query` 注解（或字段类型）自动决定匹配方式：相等 `=`、模糊 `LIKE`、范围 `BETWEEN`、集合 `IN` 等
- 拼进 `QueryWrapper`，不用手写一堆 `if (username != null) wrapper.eq(...)`

这是 CRUD 列表页的「约定优于配置」——前端表格传什么字段名，后端就自动按什么过滤。

> 风险：因为是自动拼接，前端可以传任意参数尝试构造查询条件，所以 `@PermissionData` 数据权限和脱敏是必要的兜底（本接口就加了）。

## 七、框架封装点③：@PermissionData 数据权限

`@PermissionData(pageComponent = "system/UserList")` 不是 MP 的，是 jeecg 的 AOP 注解：

- 根据当前登录用户的角色/部门，去查该角色配置的**数据权限规则**（`sys_permission_data_rule` 表）
- 把规则转成 SQL 片段（如 `org_code IN (本部门及子部门)`）自动追加到 `QueryWrapper`
- 实现「同是系统管理员，A 只能看销售部、B 能看全公司」的数据隔离

## 八、性能优化点：消除 N+1

`SysUserServiceImpl.java:210-226` 注释明确标了 `【性能优化】消除N+1`：

```java
// 旧写法：循环每条用户查部门名 → N+1 次查询
// 新写法：先取全部 userIds，一次性批量查
List<String> userIds = pageList.getRecords().stream().map(SysUser::getId).collect(...);
Map<String, String> useDepNames = this.getDepNamesByUserIds(userIds);     // 1 次批量
List<SysUserDepartIdVo> departIdVos = sysDepartMapper.queryDepartIdVosByUserIds(userIds); // 1 次批量
```

分页返回 10 条，旧写法要 10 次部门查询，新写法只要 2 次。这是列表接口的标准优化套路。

## 九、安全点：字段级脱敏（GHSA-8cj9-3528-wp9p）

`SysUserController.java:152-209`：即使通过了 `@RequiresPermissions`，如果用户只有 `system:user:select`（选人组件用）而没有 `system:user:list`，响应会做字段级脱敏——只保留 `USER_LIST_VISIBLE_FIELDS` 白名单（id/username/realname/avatar 等），手机号、邮箱、生日、租户等一律反射置 null。用白名单而非逐字段清空，避免实体新增字段时遗漏泄露。

## 十、排错抓手

| 现象 | 排查方向 |
|---|---|
| 分页不生效，返回全部数据 | 查 `MultiDataSourcePaginationInnerInterceptor` 有没有注册进 Spring；或 `Page` 对象有没有真正传给 `this.page()` |
| total 总是 0 | count 查询被关了（`setSearchCount(false)`）；或原 SQL 太复杂 count 解析失败（看日志有没有 `optimizeCountSql` 相关警告） |
| LIMIT 位置错 / SQL 语法错 | 拦截器注册顺序：租户拦截器必须在分页之前；多数据源时方言探测是否命中正确库 |
| SQL Server 报 error 169 | ORDER BY 有重复列，`dedupOrderBy` 没生效——确认 `MultiDataSourcePaginationInnerInterceptor` 在用而非原生 `PaginationInnerInterceptor` |
| 某用户看不到本应看到的数据 | 查 `@PermissionData` 数据权限规则：该角色的数据范围是不是被限缩了；或多租户 `OPEN_SYSTEM_TENANT_CONTROL` 开了但用户没归到正确租户 |
| 接口慢 | 开慢 SQL 日志看 count 查询；大表可 `setSearchCount(false)` 或对 where 条件字段建索引；检查有没有 N+1 |