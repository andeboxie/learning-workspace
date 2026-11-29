# learning-workspace

个人全技术栈学习与项目工作区。以可运行业务项目检验知识，以真实复用需求驱动组件库，
通过 SDD、TDD、闭卷复述和间隔复习验证掌握程度。

## 项目索引

| 项目 | 类型 | 当前状态 | 说明 |
|---|---|---|---|
| java_components | Java 组件库 | 已迁入；auth 迭代 1 暂停，测试基线为红灯 | 登录会话等通用组件 |
| vue3_components | Vue3 组件库 | 已迁入；以实际测试结果为准 | 复用既有组件、测试与规格 |
| java_project | Spring Boot 运行项目 | 待创建 | 任务管理后端 |
| vue3_project | Vue3 运行项目 | 待创建 | 任务管理前端 |

## 学习文档

- 工作区规格：docs/specs/workspace/
- 执行计划：docs/plans/
- 每周计划与滚动目标：docs/roadmap/
- 每日归档：docs/daily/
- 日报模板：docs/templates/daily-report.md
- 架构与请求链路：docs/architecture/

## 核心纪律

1. 学习者手工编码，先规格、再测试、后实现。
2. 测试以真实 Tests run/测试总数为证据，不只看 BUILD SUCCESS。
3. 组件按需开发，禁止复制源码复用。
4. 每天先复习，再学新内容；闭卷正确率低于 80% 时减少新内容。
5. 日报记录真实 commit、产出、正确率、卡点和明日第一件事。

# Java 构建产物
target/
*.class
*.log

# Node/Vue 构建产物
node_modules/
dist/
coverage/
.vite/

# IDE
.idea/
.vscode/
*.iml

# 系统文件
.DS_Store
Thumbs.db

# 本地环境变量
.env
.env.*
!.env.example

# 临时文件
*.tmp