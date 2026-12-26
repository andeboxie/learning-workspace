# jeecg-boot 登录日志写入链路

> 12-26 知识沉淀。来源：真实走读 `F:\project\jeecg-boot`。
> 关键结论：jeecg-boot 登录日志**不走 MQ 异步**，是「同步直写 + try-catch 故障隔离」。与 learning-workspace 自己 auth-demo 的 MQ 方案做对比学习。
> 验收：能闭卷说出登录日志的写入入口、汇聚点、真实 SQL，以及为什么 jeecg 选同步而不选 MQ。

## 一、先核实结论：jeecg-boot 登录日志不走 MQ

三项核查证据：

| 核查项 | 结果 |
|---|---|
| `@RabbitListener` / `RabbitTemplate` / `convertAndSend` | 只在 test 演示模块和网关路由服务，系统日志路径里一个都没有 |
| `@Async` 注解 | 全后端 0 处匹配 |
| 登录日志入口 `addLog` 实现 | 直接调 `baseCommonMapper.saveLog()` 写库（`BaseCommonServiceImpl.java:40 / :89`） |

所以 jeecg-boot 的设计是：**同步直写 + try-catch 故障隔离**，不是 MQ 异步解耦。

## 二、写入链路
[入口1] LoginController.login() 登录成功
│  baseCommonService.addLog("用户名: xxx,登录成功！", LOG_TYPE_1, null, loginUser)
│                                          LoginController.java:134
▼
[入口2] 所有标注 @AutoLog 的接口方法
│  AutoLogAspect.around() → saveSysLog() → baseCommonService.addLog(dto)
│                                          AutoLogAspect.java:65 / :121
▼
BaseCommonServiceImpl.addLog(logContent, logType, operateType, user)   ← 两入口汇聚
│  BaseCommonServiceImpl.java:48-94
│  1. IdWorker 生成分布式 id
│  2. 从 HttpServletRequest 取 IP、客户端类型(PC/APP)
│  3. user 为空则从 Shiro 会话取当前登录用户
│  4. 组装 LogDTO
▼
BaseCommonServiceImpl.addLog(LogDTO)         BaseCommonServiceImpl.java:33-45
│  try { baseCommonMapper.saveLog(logDTO); } catch { 仅 warn，不抛异常 }
▼
BaseCommonMapper.saveLog()  →  BaseCommonMapper.xml:6-26
▼
INSERT INTO sys_log (...)

## 三、真实 SQL（BaseCommonMapper.xml:6-26）

```sql
insert into sys_log (
    id, log_type, log_content, method, operate_type,
    request_url, request_type, request_param, ip,
    userid, username, cost_time, create_time, create_by,
    tenant_id, client_type
) values (
    #{dto.id}, #{dto.logType}, #{dto.logContent}, #{dto.method}, #{dto.operateType},
    #{dto.requestUrl}, #{dto.requestType}, #{dto.requestParam}, #{dto.ip},
    #{dto.userid}, #{dto.username}, #{dto.costTime}, #{dto.createTime}, #{dto.createBy},
    #{dto.tenantId}, #{dto.clientType}
)
```

落到 `sys_log` 表。登录日志 `log_type = 1`（`CommonConstant.LOG_TYPE_1`）。

## 四、两个日志入口的区别

| 入口 | 触发方式 | log_type | 典型场景 |
|---|---|---|---|
| **手动调 addLog** | 代码显式调用 | 登录时传 `LOG_TYPE_1`（登录日志） | 登录成功/失败、退出、注册等关键身份动作 |
| **@AutoLog 注解切面** | 方法标注注解，AOP 环绕 | 注解 `logType()` 指定，通常 `LOG_TYPE_2`（操作日志） | 普通业务接口（增删改查），自动记录请求参数、耗时、方法名 |

两条路最终汇聚到同一个 `BaseCommonServiceImpl.addLog` → 同一条 `saveLog` INSERT。

### @AutoLog 切面细节（AutoLogAspect.java:56-122）
@Around("@annotation(AutoLog)")

1. point.proceed() 先执行业务方法
2. 计算耗时 time
3. saveSysLog(): 从注解取内容/类型；method=类名.方法名()；
   从 request 取 IP、参数（过滤 ServletRequest/Response/MultipartFile，超 500 字符截断）；
   从 Shiro 取当前用户；baseCommonService.addLog(dto)

> 注意：切面是 `@Around` 且 `point.proceed()` 在最前——**业务执行完才写日志**。若业务抛异常，`proceed()` 把异常外抛，`saveSysLog` 不执行。所以失败的业务操作不会被切面记录（除非异常被吞）。这与登录手动 `addLog` 的差异：登录失败日志是 Controller 显式调的，不依赖切面。

## 五、故障隔离设计（替代 MQ 的关键）

`BaseCommonServiceImpl.addLog`（`:38-44` 和 `:88-93`，注释标 `JT-238`）：

```java
try {
    baseCommonMapper.saveLog(sysLog);
} catch (Exception e) {
    log.warn(" LogContent length : " + sysLog.getLogContent().length());
    log.warn(e.getMessage());
}
```

这就是 jeecg-boot 选「同步写 + try-catch」而非「MQ 异步」的原因：
- **日志写失败不能影响主业务**：try-catch 吞异常只打 warn，登录接口不会因日志表异常而失败。
- **不引入 MQ 运维复杂度**：低代码平台日志量可控，同步写延迟可接受；引入 RabbitMQ 反而增加中间件依赖和一条需维护的消息链路。

## 六、对比：jeecg-boot（同步直写）vs learning-workspace auth-demo（MQ 异步）

| 维度 | jeecg-boot 登录日志 | auth-demo（MQ 异步） |
|---|---|---|
| 写入方式 | Controller/Aspect 线程同步 INSERT | 生产者发 MQ → 消费者线程 INSERT |
| 业务与日志耦合 | 同线程，try-catch 隔离异常 | 完全解耦，消息积压时业务不受影响 |
| 延迟 | 多一次 DB 写 RT 叠加到接口响应 | 接口只花发消息时间，响应更快 |
| 可靠性 | 写失败只打 warn，**日志会丢** | MQ 持久化 + 重试，**日志不丢**（可能重复，需幂等） |
| 故障面 | 日志表挂 → 接口仍可用，日志丢失 | MQ 挂 → 业务接口可能阻塞，或需降级直写 |
| 中间件依赖 | 无额外依赖 | 需维护 RabbitMQ 集群 |

> learning-workspace 项目记忆：「操作日志查询接口不做缓存：日志由 MQ 消费者直写表（绕过缓存层），缓存会脏，直接查 DB」——那是 MQ 方案下的一致性考量。jeecg-boot 同步写不存在此问题，写读直连同一张表，天然一致。

## 七、排错抓手

「登录日志没写进 sys_log」时按序查：

1. **确认写入点唯一**：全仓搜 `saveLog`，确认 `BaseCommonServiceImpl.addLog` 是唯一入口（已核实）。
2. **看 warn 日志**：`LogContent length` 或异常堆栈——有则说明 `saveLog` 抛异常被吞，常见原因 `log_content` 超长或字段类型不匹配。
3. **确认登录走到 step.7**：`LoginController.java:132-134`，只有前面 6 步都通过才调 `addLog`；登录失败时 `checkUserIsEffective` 也会各自调 `addLog`（`SysUserServiceImpl.java:794/800/806`）。
4. **查表**：`SELECT * FROM sys_log WHERE log_type=1 ORDER BY create_time DESC LIMIT 10;`