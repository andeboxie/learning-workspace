# 工作区架构与请求链路

- 日期：2026-11-29
- 状态：骨架已落地——java_project / vue3_project 已创建并通过启动验证；业务链路按周计划推进
- 依据：docs/specs/workspace/2026-11-29-learning-workspace-design.md 第 2、3 节

## 图一：工作区架构图

- 整个 learning-workspace 是唯一 Git 仓库根，四个项目目录均不含嵌套 .git。
- 运行项目对组件库的依赖走包管理器（Maven 本地依赖 / pnpm 本地依赖），禁止复制源码。
- 组件库只在出现真实复用需求时新增内容，auth 组件当前暂停。

```text
learning-workspace/  (唯一 Git 仓库根)
│
├── java_components/      Java 通用组件库（已迁入，独立构建）
│     └── auth 组件（迭代 1 暂停，测试基线红灯 4 Errors，按计划保留）
├── vue3_components/      Vue3 通用组件库（已迁入，独立构建，292 用例基线全绿）
│
├── java_project/         任务管理 Spring Boot 后端（已创建骨架，启动验证通过）
│     ┆ 复用方式：Maven 依赖 java_components（按需，不复制源码）
├── vue3_project/         任务管理 Vue3 前端（已创建骨架，启动验证通过）
│     ┆ 复用方式：pnpm 依赖 vue3_components（按需，不复制源码）
│
└── docs/                 学习与规格文档（spec / plan / roadmap / daily / architecture）
```

依赖方向：vue3_project → vue3_components；java_project → java_components；
java_project ↔ vue3_project 仅通过 HTTP API 联调，无共享代码。

## 图二：请求链路图（第一周目标链路）

对应周计划 12-01（MVC 链路、Filter/Interceptor 日志）、12-04（Axios 页面）、
12-05（全链路联调）。骨架阶段先跑通"页面 → 后端"最小闭环，数据库与组件接入按周计划推进。

```text
浏览器
  │  用户操作
  ▼
vue3_project (Vite 开发服务器)
  │  页面组件（按需复用 vue3_components）
  │  Axios 发起 HTTP 请求  GET /api/tasks
  ▼
java_project (Spring Boot 内嵌 Tomcat)
  │  Filter（日志记录请求进入）
  ▼
DispatcherServlet（MVC 入口分发）
  │  ▼ Interceptor（链路耗时日志）
  ▼
Controller  @RestController  /api/tasks
  │  参数绑定与校验
  ▼
Service（业务逻辑，后续按需复用 java_components）
  │
  ▼
Mapper（MyBatis-Plus，12-03 接入）
  │  SQL
  ▼
MySQL（12-02 建表：用户表 / 任务表）

响应沿原链路返回：Mapper → Service → Controller → Interceptor → Filter →
HTTP JSON → Axios → 页面渲染（加载 / 空 / 失败三种行为，12-04 验收）
```

## 当前真实状态

| 环节 | 状态 | 证据 |
|---|---|---|
| 工作区迁移与根 Git | 已完成 | commit 3bd3d4f |
| 组件库基线 | Java 红灯 4 Errors（已知）/ Vue 292 用例全过 | Task 5 输出 |
| java_project | 已创建骨架，启动验证通过 | Started TaskApplication in 2.02s；/api/health 返回 {"status":"UP"}；嵌套 .git False |
| vue3_project | 已创建骨架，启动验证通过 | VITE ready in 2900ms；浏览器确认默认页；嵌套 .git False |
| 数据库 / 全链路 | 未开始 | 周计划 12-02 / 12-05 |