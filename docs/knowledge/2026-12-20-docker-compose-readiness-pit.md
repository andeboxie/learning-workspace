
# docker-compose 全链路拉起的两个坑：Windows 端口保留 & 容器就绪等待

> 12-20 全链路联调实录。用 docker-compose 把 rabbitmq + xxl-job-admin 编排到一套时，

> 真实踩到两个坑，均有终端证据。扎根本项目 docker-compose.yml。

## 坑一：Windows 端口"没人监听却 bind 不了"——Hyper-V 动态保留端口

### 现象

`docker compose up -d` 起 rabbitmq 失败，报错：

但此时 `netstat` 显示 **5672 没有任何进程在监听**——端口明明是"空"的，却 bind 不了。同一台机器 12-16 还能用 5672，今天突然不行。

### 根因

Windows 的 Hyper-V / WSL2 会在启动时从动态端口范围里**随机保留一段端口**给系统使用（`excludedportrange`），落在这段范围内的端口，普通进程/Docker 都 bind 不了，哪怕没人在用。**机器重启后保留范围会漂移**，所以昨天能用的端口今天可能被划进保留区。这是 Windows 独有问题，Linux/macOS 没有。

### 诊断

```powershell

# 看 5672 是否落在保留范围内
netsh interface ipv4 show excludedportrange protocol=tcp

# 确认无真实进程监听
netstat -ano | findstr ":5672"

```
如果 excludedportrange 覆盖了 5672 且 netstat 无监听，即确认是保留端口问题。

### 修复（管理员 PowerShell）

重置 Windows NAT 服务，让它重新分配保留范围，把 5672 让出来：

```powershell
net stop winnat
net start winnat

```
然后重启 Docker Desktop（或 `docker compose down` 再 `up`）。若 `net stop winnat` 拒绝停止，直接重启机器。

### 固化认知

- `forbidden by its access permissions` + 端口无人监听 = Windows 保留端口，不是端口被占。

- 中间件端口（5672/6379/3306）跨重启突然 bind 失败，先查 `excludedportrange`，别反复重启 Docker 浪费时间。

## 坑二：容器"Up" ≠ 服务就绪——`depends_on` 只等进程不等应用

### 现象（今天实测对比）

`docker compose up -d` 返回成功后**立刻**观测：
等 25 秒后：

同一容器，立刻 curl 是 `000`（Connection refused），25 秒后才 `200`。

### 根因

- `docker compose up` 成功、容器显示 `Up`，只代表**容器进程启动了**，不代表里面的应用（Erlang broker / Spring Boot）已能接受连接。

- `depends_on` 默认只保证**容器启动顺序**（A 起来了再启 B），**不保证 A 的应用就绪**。如果 B 启动后立刻连 A，会撞 `Connection refused`。

- 慢启动服务（Erlang、JVM）尤其明显：rabbitmq 给了 `start_period: 20s`，xxl-job-admin 启动花了 12 秒（日志 `Started XxlJobAdminApplication in 12.042 seconds`）。

### 修复

用 **healthcheck + `depends_on: condition: service_healthy`** 替代裸 `depends_on`：

```yaml
rabbitmq:
  healthcheck:
    test: ["CMD", "rabbitmq-diagnostics", "-q", "ping"]
    interval: 10s
    timeout: 5s
    retries: 5
    start_period: 20s

# 依赖方：
some-app:
  depends_on:
    rabbitmq:
      condition: service_healthy   # 等 rabbitmq 真正 healthy 再启动

```

注意：并非所有镜像都有可用的 healthcheck 命令。xxl-job-admin 镜像**不含 curl/wget**（实测 `docker exec xxl-job-admin curl ...` 报 `executable file not found`），无法在容器内做 HTTP 探活——这类服务的就绪性只能靠 `docker logs` + 外部访问确认，不能靠 healthcheck。

### 固化认知

- 看到容器 `Up` 就认为服务好了 → 错。必须看 `healthy` 或亲自 curl/ping。

- 联调时后端连不上中间件，先确认中间件容器是不是还在 `starting`/`unhealthy`，别急着改后端代码。

- 本项目 java_project 是本机 `mvn` 启动（不在 compose 里），所以 readiness 靠人工确认中间件 healthy 后再起后端；如果后端也容器化，必须配 `condition: service_healthy`。

## 今日联调结论

两个坑排掉后，全链路跑通：

- 中间件：rabbitmq healthy（curl 200 / ping succeeded）、xxl-job-admin 连上 MySQL 启动完成

- 业务链路：登录 → 建任务 taskId=18 → 缓存失效 → MQ 投递 → 消费落库 id=5 → 前端操作日志页可见

- 定时链路：taskDailyStatsJob 可在管理台触发（admin 健康）
