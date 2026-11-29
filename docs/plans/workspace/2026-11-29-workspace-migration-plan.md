# 统一学习工作区迁移与基线实施计划

> 执行方式：学习者手工执行；每完成一个检查点，把真实输出交给指导者验收。
> 本计划只处理迁移、基线、根 Git 和日报模板，不创建两个运行项目，不修复旧组件。

**目标**：把两个已有组件库迁入统一工作区，建立单仓库与可核验的测试基线。

**架构**：父工作区管理学习文档和 Git；组件库保持独立构建。运行项目在下一计划创建。

**技术栈**：PowerShell、Git、Maven/JDK 17、Node 24、pnpm 11、Vitest。

**范围外**：java_project/vue3_project 骨架、auth 红灯修复、业务功能开发。

---

### Task 1：停止占用进程并做迁移前检查

- [√] 1.1 停止两个旧项目的 Vite、Maven、Java 等运行进程；不要使用会误伤 IDE 的全局 Node 进程清理命令。
- [√] 1.2 关闭旧项目内正在编辑的文件和集成终端，保留一个位于 F:\project 的外部 PowerShell。
- [√] 1.3 执行：

```powershell
$root = 'F:\project\learning-workspace'
$checks = [ordered]@{
  JavaSource = 'F:\project\java workspace\java_components'
  VueSource = 'F:\project\web workspace\vue3-components'
  Workspace = $root
  JavaTarget = "$root\java_components"
  VueTarget = "$root\vue3_components"
}
foreach ($item in $checks.GetEnumerator()) {
  '{0}={1}' -f $item.Key, (Test-Path -LiteralPath $item.Value)
}
```

预期：JavaSource/VueSource/Workspace 为 True；JavaTarget/VueTarget 为 False。
- [√] 1.4 检查 Vue 旧仓库是否有未提交内容，仅查看，不提交、不清理：

```powershell
git -C 'F:\project\web workspace\vue3-components' status --short
```

无论是否为空都不修改源码；记录输出，供迁移后对照。
- [√] 1.5 将 1.3、1.4 输出交给指导者，等待放行。

### Task 2：物理迁移两个组件库

- [√] 2.1 在外部 PowerShell 执行：

```powershell
Move-Item -LiteralPath 'F:\project\java workspace\java_components' `
  -Destination 'F:\project\learning-workspace\java_components'

Move-Item -LiteralPath 'F:\project\web workspace\vue3-components' `
  -Destination 'F:\project\learning-workspace\vue3_components'
```

- [√] 2.2 验证：

```powershell
Test-Path -LiteralPath 'F:\project\learning-workspace\java_components\pom.xml'
Test-Path -LiteralPath 'F:\project\learning-workspace\vue3_components\package.json'
Test-Path -LiteralPath 'F:\project\java workspace\java_components'
Test-Path -LiteralPath 'F:\project\web workspace\vue3-components'
```

预期依次为 True、True、False、False。
- [√] 2.3 如果 Move-Item 报“被占用/拒绝访问”，停止重试，记录报错并检查残留进程；不要改用复制后删除。

### Task 3：清理 Vue 嵌套 Git 元数据

- [√] 3.1 再次确认删除目标是新工作区内的旧元数据，而非源码：

```powershell
Test-Path -LiteralPath 'F:\project\learning-workspace\vue3_components\.git'
```

预期 True。
- [√] 3.2 所有者已明确授权删除该旧 .git，执行：

```powershell
Remove-Item -LiteralPath 'F:\project\learning-workspace\vue3_components\.git' `
  -Recurse -Force
```

- [√] 3.3 验证：

```powershell
Test-Path -LiteralPath 'F:\project\learning-workspace\vue3_components\.git'
Test-Path -LiteralPath 'F:\project\learning-workspace\vue3_components\src'
Test-Path -LiteralPath 'F:\project\learning-workspace\java_components\.git'
```

预期 False、True、False。第三项若不是 False，停止并报告，不擅自删除。

### Task 4：创建工作区根 README 与 .gitignore

- [ ] 4.1 创建 F:\project\learning-workspace\.gitignore：

```gitignore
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
```

- [√] 4.2 创建 F:\project\learning-workspace\README.md：

```markdown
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
```

### Task 5：建立迁移后的真实测试基线

- [√] 5.1 Java 构建配置检查：

```powershell
mvn -f 'F:\project\learning-workspace\java_components\pom.xml' validate
```

预期 BUILD SUCCESS。

- [√] 5.2 Java 已知红灯基线：

```powershell
mvn -f 'F:\project\learning-workspace\java_components\pom.xml' test
```

预期仍因 auth-core 的 package/访问问题失败。记录真实错误，不在本计划修复。
- [√] 5.3 Vue 依赖与测试：

```powershell
pnpm --dir 'F:\project\learning-workspace\vue3_components' install
pnpm --dir 'F:\project\learning-workspace\vue3_components' test
pnpm --dir 'F:\project\learning-workspace\vue3_components' type-check
```

记录测试文件数、测试总数、失败数和类型检查结果。若失败，停止并报告，不顺手重构。
- [√] 5.4 将 Java/Vue 的真实输出交给指导者审查。

### Task 6：建立父工作区 Git 并完成首次提交

- [√] 6.1 初始化：

```powershell
git -C 'F:\project\learning-workspace' init
git -C 'F:\project\learning-workspace' branch -M main
```

- [√] 6.2 暂存并检查：

```powershell
git -C 'F:\project\learning-workspace' add README.md .gitignore docs java_components vue3_components
git -C 'F:\project\learning-workspace' status --short
```

确认没有 node_modules、target、dist、.env 被暂存。
- [√] 6.3 提交：

```powershell
git -C 'F:\project\learning-workspace' commit -m "chore: 建立统一学习工作区并迁移组件库"
git -C 'F:\project\learning-workspace' log -1 --oneline
```

记录真实提交哈希。
- [√] 6.4 提交后检查：

```powershell
git -C 'F:\project\learning-workspace' status --short
```

预期为空；若不为空，只报告，不盲目提交。

### Task 7：落地日报模板并准备当日归档

- [√] 7.1 创建 docs/templates/daily-report.md：

```markdown
# 每日学习归档

日期：
固定时段是否完成：
新学内容：
复习内容：
代码 commit：
产出/正确率：
卡点：
明日第一件事：

## 掌握等级

| 知识点 | 等级（L1-L7） | 验证证据 |
|---|---|---|

## 复习记录

| 来源日期 | 复习类型（D1/D3/D7/D30） | 正确率 | 是否需降级 |
|---|---|---|---|
```

- [√] 7.2 创建 docs/daily/2026-11-29.md，复制日报模板，先填写已发生的迁移事实；
未执行的运行项目任务留到当天后续计划完成后填写，不预写“已完成”。
- [√] 7.3 当日最终完成后，再提交学习记录：

```powershell
git -C 'F:\project\learning-workspace' add docs
git -C 'F:\project\learning-workspace' commit -m "docs: 归档 2026-11-29 学习记录"
```

## 验收清单

- 两个组件库已移动，不是复制出第二份。
- Vue 旧 .git 已清理，源码、测试和规格仍存在。
- 根 README 与真实项目状态一致。
- Java/Vue 基线均有真实命令输出。
- 根 Git 无嵌套仓库，无构建产物入库。
- 当日 commit 哈希真实可查。
- auth 红灯保持原状，等待主线需要登录时继续。