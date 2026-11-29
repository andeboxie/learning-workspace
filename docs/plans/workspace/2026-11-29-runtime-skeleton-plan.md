# 运行项目骨架计划（java_project / vue3_project）

- 日期：2026-11-29
- 前置：迁移计划已完成（commit 3bd3d4f），双基线证据已归档
- 执行方式：学习者手工执行；目标为两个可启动的空项目加最小联通证据，不写业务功能
- 时间：今晚固定时段或滚动到 11-30；若滚动，先完成 D1 复习再做骨架

## Task 1：创建 java_project（Spring Boot 后端骨架）

- [√] 1.1 手工建立目录结构与 pom.xml：parent 用 spring-boot-starter-parent 3.5.x，
      依赖仅 spring-boot-starter-web 与 spring-boot-starter-test（test 范围），Java 17
- [√] 1.2 主启动类（@SpringBootApplication）与 application.yml（port 8080）
- [√] 1.3 最小健康接口 HealthController：GET /api/health 返回 {"status":"UP"}
- [√] 1.4 启动验证：mvn spring-boot:run，记录 Tomcat started on port 8080 日志；
      另开终端 curl http://localhost:8080/api/health 确认 200
- [√] 1.5 检查 java_project 下无嵌套 .git（Test-Path 预期 False）

## Task 2：创建 vue3_project（Vue3 前端骨架）

- [√] 2.1 pnpm create vite vue3_project --template vue-ts（在 learning-workspace 根执行）
- [√] 2.2 pnpm --dir 'F:\project\learning-workspace\vue3_project' install
- [√] 2.3 保留脚手架默认演示页面不清理，页面改造属 12-04 任务
- [√] 2.4 启动验证：pnpm --dir 'F:\project\learning-workspace\vue3_project' dev，
      记录 VITE ready 与 Local 地址，浏览器打开默认页
- [√] 2.5 检查 vue3_project 下无嵌套 .git（Test-Path 预期 False）

## Task 3：骨架级联通验证

- [√] 3.1 后端 health 请求证据（响应体 UP）；前端 dev 运行证据（VITE ready）
- [√] 3.2 不配置 /api 代理——Axios 与代理属 12-04 任务，骨架只验证双方各自可启动

## Task 4：入库与文档同步

- [√] 4.1 git add java_project vue3_project 前先 status --short 检查无 target/、node_modules
- [√] 4.2 更新根 README 项目索引：两项目状态 待创建 → 已创建（骨架）
- [√] 4.3 更新架构文档"当前真实状态"表
- [√] 4.4 日报补充启动证据与真实 commit 哈希

## 验收清单

- Tomcat 启动日志 + health 200 响应真实可查
- VITE ready + 默认页面浏览器可开
- 根仓库无嵌套 .git、无构建产物入库
- README 与架构文档状态与实际一致
- commit 哈希记入日报