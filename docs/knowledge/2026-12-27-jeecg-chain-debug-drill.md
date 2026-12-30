# jeecg-boot 全链路排错演练（12-27）

> 12-27 计划任务：全链路排错演练，3 个故障场景 15 分钟内定位。
> 素材来源：12-26 落地的四份链路文档 `docs/trace/`（login / menu-permission / login-log / user-list-page）。
> 演练方式：闭卷——先给现象 + 排查框架提示，自行推路径和验证 SQL，再对答案。
> 验收：闭卷复验时能独立定位 3 个场景，不出现框架命名混淆。

## 一、演练总评

| 场景 | 现象 | 根因方向 | 判定 | 主要偏差 |
|---|---|---|---|---|
| 一 | 某用户登录后左侧菜单只剩首页 | 授权层级缺失 | 部分正确 | 表名/字段名用了 RuoYi；机制描述不准 |
| 二 | 用户列表分页 total=0 但 DB 有数据 | @PermissionData 数据权限 | 部分正确 | 把租户并列当嫌疑（默认关）；验证方法不具体 |
| 三 | 登录成功跳首页 404，刷新仍 404 | 首页 component 路径配错 | 正确 | 验证 SQL 可补字段 |

**横向最大问题：框架命名混淆。** 把 RuoYi 的 `sys_role_menu` / `menu_id` 写进 jeecg 排查，导致验证 SQL 会「表不存在」，根因无法坐实。闭卷前必须清零。

## 二、场景一：某用户登录后左侧菜单只剩首页

### 现象
- admin 登录正常，菜单完整。
- 新建用户 test01，分配了一个角色，该角色勾选了「系统管理 → 用户管理」的权限。
- test01 登录后左侧菜单只有「首页」，用户管理菜单完全看不到。
- F12：`GET /sys/permission/getUserPermissionByToken` 返回 200，但 `menu` 数组只有 1 条（首页）。

### 根因（标准答案）
角色**只授权了按钮（menu_type=2），没授权父级菜单（menu_type=1）和目录（menu_type=0）**。
- `queryByUser` 的三段 UNION 命中了按钮行（返回成功，不是未命中）。
- `getPermissionJsonArray` 按 `parent_id` 建树时，这些按钮找不到父节点 → 变成孤儿节点被丢弃 → menu 数组里没有可渲染的菜单。
- 为什么「只剩首页」：`SysPermissionController.java:267-289` 的兜底机制——`hasIndexPage(metaList, defIndexCfg)` 发现授权列表里没有首页，就 `metaList.add(0, indexMenu)` 临时补一条。所以无论授没授权，首页一定在。

### 正确验证 SQL（jeecg 真实表名）
```sql
-- 1. 取 test01 的角色
SELECT c.role_id, r.role_name
FROM sys_user_role c JOIN sys_role r ON c.role_id = r.id
WHERE c.user_id = (SELECT id FROM sys_user WHERE username = 'test01');

-- 2. role_id 代入，看该角色关联的 permission 及 menu_type
SELECT p.id, p.name, p.parent_id, p.menu_type, p.status
FROM sys_permission p
WHERE p.id IN (SELECT permission_id FROM sys_role_permission WHERE role_id = '<role_id>');
-- 若返回全是 menu_type=2，没有 0/1 → 根因坐实
```

### 正确修复
去「角色授权」界面把「用户管理」的父级目录（menu_type=0）和菜单（menu_type=1）也勾选保存——至少要把按钮的所有祖先节点一并授权，树才能建出来。不是「修正 menu_id 指向」。

### 闭卷偏差记录
- ❌ 误用表名 `sys_role_menu` → 应为 `sys_role_permission`；字段 `menu_id` → 应为 `permission_id`（见下方差异表）。
- ❌ 描述「UNION 查询未命中」不准，实际是命中了按钮行但建树时被丢弃。

## 三、场景二：用户列表分页 total 始终为 0，但数据库里有数据

### 现象
- 用户管理页面表格空，底部「共 0 条」。
- 直连 MySQL `SELECT COUNT(*) FROM sys_user WHERE del_flag = 0;` 能查到 100+ 条。
- 接口 `GET /sys/user/list` 返回 200，`result.total = 0`，`result.records = []`。
- 前端无筛选参数（query 只有 `pageNo=1&pageSize=10`）。

### 根因（标准答案）
当前用户的角色在 `sys_permission_data_rule` 里对 `system/UserList` 配了数据规则（如「本部门及以下」），但该用户 `org_code` 为空或不匹配 → `@PermissionData` 的 AOP 往 count SQL 追加的条件命中 0 行 → `total=0`、`records=[]`；直连 DB 不带该条件，所以有数据。

> 框架封装点回顾：`this.page(page, queryWrapper)` 实际跑两条 SQL——先 COUNT 后 LIMIT。total 来自 COUNT 那条，被 @PermissionData 追加的条件过滤成 0。

### 别误判：租户不是嫌疑
`OPEN_SYSTEM_TENANT_CONTROL` 默认 `false`（`MybatisPlusSaasConfig.java:48`），除非有人手改常量，否则租户过滤不生效。排查时先确认开关状态，再决定要不要列入嫌疑，避免引向死路。

### 正确验证方法
```yaml
# application.yml 开 SQL 日志
mybatis-plus:
  configuration:
    log-impl: org.apache.ibatis.logging.stdout.StdOutImpl
```
重启后调接口，**盯住控制台里 COUNT 那条 SQL 的 WHERE 子句**，看 @PermissionData 追加了什么条件把数据全滤掉。

```sql
-- 查该用户角色在用户管理菜单上配的数据规则
SELECT r.id, r.role_name, dr.rule_name, dr.rule_column, dr.rule_conditions, dr.rule_value
FROM sys_role r
JOIN sys_user_role ur ON ur.role_id = r.id
JOIN sys_permission_data_rule dr ON dr.permission_id IN (
    SELECT id FROM sys_permission WHERE component = 'system/UserList'
)
WHERE ur.user_id = (SELECT id FROM sys_user WHERE username = '<当前登录用户>');
```

### 正确修复
去「菜单管理 → 数据权限规则」调整该角色规则，或给用户补正确的部门（org_code）。快速对比：临时给当前用户加超级管理员角色，看列表是否恢复——能恢复就坐实是数据权限而非数据本身。

### 闭卷偏差记录
- ✅ 命中 @PermissionData，方向对。
- ❌ 把「租户」并列当嫌疑是误导（默认关）。
- ⚠️ 验证方法「看 MP 完整 SQL 日志」方向对但太泛，应明确盯 COUNT 那条的 WHERE。

## 四、场景三：登录成功后跳转首页报 404，刷新仍 404

### 现象
- admin 登录成功拿到 token，登录接口正常。
- 前端跳 `/dashboard/analysis`，页面 404，刷新仍 404。
- `GET /sys/permission/getUserPermissionByToken` 返回 200，`menu` 有首页那条，`codeList` 有值。

### 根因（标准答案）
`sys_permission` 表里首页记录的 `component` 字段路径配错 → 前端 `transformObjToRoute` 动态 import 失败 → 路由注册了但组件解析不到 → 404；刷新时 Pinia 重置、守卫重新拉取，DB 里还是错的 component → 依旧 404。

> 框架封装点回顾：前端 BACK 模式下，后端返回的 `component` 是字符串，`transformObjToRoute` 负责把它动态 import 成真实 .vue 组件。字符串路径必须和前端 `src/views/` 下的真实文件路径一致。

### 正确验证 SQL
```sql
SELECT id, name, url, component, component_name, is_route, hidden, menu_type
FROM sys_permission
WHERE del_flag = 0 AND (name = '首页' OR url LIKE '%dashboard%')
ORDER BY sort_no;
```

### 正确修复
把首页记录的 `component` 改成前端真实存在的组件路径（如 `dashboard/Analysis`），在「菜单管理」界面保存即可。

### 闭卷判定
✅ 正确通过。根因、机制、验证字段均自洽。

## 五、待固化：jeecg-boot vs RuoYi 表名差异（易混淆）

闭卷复验前必须清零，否则验证 SQL 会「表不存在」，根因无法坐实。

| 概念 | jeecg-boot | RuoYi |
|---|---|---|
| 菜单/权限表 | `sys_permission` | `sys_menu` |
| 角色-菜单关联表 | `sys_role_permission` | `sys_role_menu` |
| 角色-菜单关联列 | `permission_id` | `menu_id` |
| 用户-角色关联 | `sys_user_role` | `sys_user_role`（一致） |
| 菜单类型字段 | `menu_type`：0 目录 / 1 菜单 / 2 按钮 | `menu_type`：M 目录 / C 菜单 / F 按钮 |
| 逻辑删除字段 | `del_flag`（0 正常 / 1 删除，@TableLogic） | `del_flag`（0 正常 / 2 删除） |

记忆口诀：**jeecg 用 permission 不用 menu，关联列带 permission_id**。

## 六、待固化：默认配置先确认再怀疑

排查时把这些框架默认行为当已知条件，先确认开关，再决定是否列入嫌疑：

| 开关/行为 | 默认值 | 位置 | 误判风险 |
|---|---|---|---|
| `OPEN_SYSTEM_TENANT_CONTROL` | `false`（多租户关闭） | `MybatisPlusSaasConfig.java:48` | 没确认就怀疑租户过滤，引向死路 |
| `@TableLogic` 自动加 `del_flag=0` | 开启 | 实体字段注解 | 以为查不到数据是表空，实际是逻辑删除过滤 |
| 分页拦截器自动跑 COUNT + LIMIT | 开启 | `MybatisPlusSaasConfig` 注册 | total=0 时不知道该盯哪条 SQL |
| 首页兜底补菜单 | 开启 | `SysPermissionController.java:267-289` | 以为用户有授权（实际只剩首页是兜底补的） |

## 七、复验计划（D1/D3/D7）

- **D1（12-28）**：闭卷默写三个场景的根因 + 验证 SQL（用 jeecg 真实表名），不看本文档。全对则场景一、二「出本」；错则保留。
- **D3（12-30）**：打乱场景顺序，限时每题 10 分钟定位，重点检验表名是否还混。
- **D7（01-03）**：换一个新场景（如「按钮不显示」「登录失败计数清不掉」），复用本文档的排查框架验证迁移能力。

## 八、D1 复验记录（12-28）

> 闭卷默写，不看本文档。结果与 12-27 演练答案逐字相同——说明文档纠正未真正吸收，记住的仍是原错误答案。

### 判定汇总

| 场景 | 判定 | 核心问题 | 是否出本 |
|---|---|---|---|
| 一 菜单只剩首页 | 未通过 | 表名混淆仍在（又写成 sys_role_menu/menu_id）+ 机制仍错 | 否，D3 必验 |
| 二 total=0 | 部分通过 | 根因方向对，但「租户」仍被并列当嫌疑 | 否，D3 重点验 |
| 三 首页 404 | 通过 | 根因、字段、修复全对，表名 sys_permission 用对 | 是，移出复验 |

### 场景一未通过详情（重点纠正）

- 默写的验证 SQL：`SELECT * FROM sys_role_menu WHERE role_id = ...` —— **表名 sys_role_menu、字段 menu_id 都是 RuoYi 的**，jeecg 实际为 `sys_role_permission` / `permission_id`。此 SQL 在 jeecg 库会直接「表不存在」，根因无法坐实。
- 默写的机制：「UNION 查询未命中」——错误。UNION 命中了按钮行，真正问题是建树时按钮找不到父级（menu_type=0/1）变成孤儿被丢弃。「只剩首页」是兜底机制 `metaList.add(0, indexMenu)`（SysPermissionController.java:267-289）补的。
- 正确验证 SQL 与修复见本文第二节，D3 前必须能默写。

### 场景二未通过详情

- 默写：「@PermissionData 自动追加了**租户或**数据权限过滤条件」——「租户」必须删除。`OPEN_SYSTEM_TENANT_CONTROL` 默认 false（MybatisPlusSaasConfig.java:48），未确认开关不得列入嫌疑。
- 正确表述：@PermissionData 追加的数据权限规则（sys_permission_data_rule）命中 0 行，COUNT SQL 被过滤成 0。验证应明确「盯 COUNT 那条的 WHERE 子句」并查 sys_permission_data_rule 表。

### 纠正动作（12-28 当天执行）

将场景一正确验证 SQL 与第五节差异表手抄一遍（非复制粘贴），强制肌肉记忆。记忆口诀：**jeecg 用 permission 不用 menu，关联列带 permission_id**。

### 出本结论

- 场景三：出本（12-28 通过）。
- 场景一、二：连续两次（12-27 演练 + 12-28 D1）未通过，保留错题本，D3（12-30）必须复验；若 D3 表名仍混，需更换记忆方式（如口诀贴显眼处）。

## 九、D3 复验记录（12-30）

> 考法：打乱顺序 + 换表述（场景二换成「用户管理 total=0 但 DB 有 86 条」，场景一换成「lisi 菜单只剩首页」），防止背答案。每题限时 10 分钟。

### 总评趋势

| 题 | D1（12-28） | D3（12-30） | 趋势 | 判定 |
|---|---|---|---|---|
| 一 total=0 | 方向对（@PermissionData 数据权限），但并列提了租户 | **根因直接定成「租户过滤错误」**，数据权限方向反而丢了 | 退步 | 不出本，留 D7 |
| 二 菜单只剩首页 | 表名混 RuoYi + 机制错 | 表名**第三次**混 RuoYi + 机制仍错 | 原地踏步 | 不出本，留 D7 |

连续三次（12-27 演练 / 12-28 D1 / 12-30 D3）同一错误复现——「看文档 / 看纠正文字」的方法对这两个点已失效，必须换记忆方法。

### 第一题（total=0）未通过详情：退步了，根因跑偏

- 默写：「@PermissionData 在**租户模式下**未正确配置租户 ID，SQL 追加了错误的租户过滤条件（tenant_id=0 或 null），查不到数据。」
- 错误：`OPEN_SYSTEM_TENANT_CONTROL` 默认 false（MybatisPlusSaasConfig.java:48），此时 TenantLineInnerInterceptor **根本不注册、不追加任何 tenant_id 条件**，即使 sys_user 有 tenant_id 字段也不过滤。D1 时方向还是数据权限，D3 反而整个换成租户——退步。
- 「检查请求是否携带正确租户标识」是死路：默认没开多租户，没有租户标识这回事。
- 正确根因：当前用户角色在 sys_permission_data_rule 对 system/UserList 配了数据规则（如本部门及以下），但用户 org_code 为空或不匹配 → @PermissionData AOP 往 COUNT SQL 追加的数据范围条件命中 0 行 → total=0。与租户无关。
- 正确验证：开 SQL 日志盯 COUNT 那条的 WHERE；查 sys_permission_data_rule 表（SQL 见本文第三节）。

### 第二题（菜单只剩首页）未通过详情：表名混淆第三次复现

- 默写：「查 `sys_role_menu` 表、查 `sys_menu` 表的 enabled 状态」——仍是 RuoYi 表名。
- 错误：jeecg 是 `sys_role_permission` / `permission_id` / `sys_permission`。这条 SQL 放 jeecg 库直接「表不存在」，根因坐不实。第三次复现（12-27、12-28、12-30）。
- 机制仍错：不是「关联条件有误只返回首页」，而是 UNION 命中了按钮行（menu_type=2），getPermissionJsonArray 按 parent_id 建树时按钮找不到父级（menu_type=0/1）→ 孤儿节点被丢弃 → menu 只剩兜底补的首页（SysPermissionController.java:267-289）。
- 正确验证 SQL 与修复见本文第二节，必须能默写。

### 换记忆方法（12-30 当天执行，强制肌肉记忆）

连续三次错误说明「默读纠正」无效，改用手抄：

1. 拿纸手抄下面两行，抄 3 遍：
   - `jeecg：菜单表 = sys_permission，角色-菜单关联表 = sys_role_permission，列 = permission_id`
   - `jeecg：OPEN_SYSTEM_TENANT_CONTROL 默认 false，租户不开启，total=0 先查数据权限不查租户`
2. 抄完合上书默写一遍，对了才算数，错了重抄。

原理：前三次都是「眼睛看了、脑子说懂了、手没动过」，输出时仍是旧答案。手写强制压进运动记忆。

### 出本结论与 D7 预案

- 第一题、第二题：连续三次未通过，不出本，保留错题本到 **D7（01-03）**。
- 场景三：已出本（12-28），不再复验。
- D7 考法：再换表述。若表名仍写成 sys_role_menu、第一题仍提租户 → **降级处理**：承认这两个点闭卷记不住，改为「允许查 overview.md 表名速查表作答」，不再强求闭卷（遵循项目记忆中「闭卷未通过可降级为辅助模式」的先例）。