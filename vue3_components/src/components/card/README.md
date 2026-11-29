# VcCard 组件归档

## 1. 元数据

| 字段 | 值 |
|---|---|
| 组件名 | `VcCard` |
| 分类 | 数据展示 |
| 所属阶段 | Stage-3 |
| 组件文件 | [./Card.vue](./Card.vue) |
| Props 定义 | [./CardProps.ts](./CardProps.ts) |
| Emits 定义 | [../../emits/CardEmits.ts](../../emits/CardEmits.ts) |
| 枚举依赖 | [../../enums/ShadowStateEnum.ts](../../enums/ShadowStateEnum.ts) |
| 测试文件 | [./Card.test.ts](./Card.test.ts) |
| 规格文档 | [../../../docs/stage-3-display/Card.spec.md](../../../docs/stage-3-display/Card.spec.md) |
| 依赖组件 | 无 |
| 测试状态 | 37/37 全绿 |

---

## 2. 设计意图

提供内容容器，将相关信息分组展示，支持标题、操作区、正文区域、折叠与头部分割线。常用于卡片列表、仪表盘、详情摘要等场景。

**不解决**：卡片网格布局（留给 Layout / Grid）、卡片内嵌表单（Form 已覆盖）、折叠过渡动画（视觉层后续补充）、分割线样式定制（固定 1px 实线 + 全局边框色，不做粗细 / 颜色 / 虚实配置）。

**与 Tag / Badge 等标记类组件的核心差异**：Tag / Badge 是轻量状态标记，关心"某个东西是什么状态"；Card 是内容容器，关心"一组内容如何组织"（头部 / 正文 / 操作区三段式结构），自身不携带业务状态，折叠是它唯一的交互能力。

---

## 3. API 规格

### 3.1 Props

| 名称 | 类型 | 默认值 | 必填 | 行为说明 |
|---|---|---|---|---|
| `title` | `string` | - | 否 | 卡片标题 |
| `shadow` | `ShadowState`（`'always' \| 'hover' \| 'never'`） | `'always'` | 否 | 阴影模式 |
| `border` | `boolean` | `true` | 否 | 是否显示边框 |
| `bodyStyle` | `Record<string, string \| number>` | - | 否 | 正文区域的 style |
| `headerClass` | `string` | - | 否 | 头部额外 class |
| `collapsible` | `boolean` | `false` | 否 | 是否启用折叠能力；为 true 且存在头部时渲染切换按钮 |
| `collapsed` | `boolean` | `false` | 否 | 折叠状态，配合 `v-model:collapsed` 使用 |
| `divider` | `boolean` | `false` | 否 | 是否显示头部与正文之间的分割线；为 true 且存在头部时，头部节点 class 含 `vc-card__header--divider` |

`shadow` 的类型来自 `ShadowStateEnum` 导出的 `ShadowState` union，默认值取 `ShadowStateEnum.Always`，不硬编码字符串。

### 3.2 Emits

| 事件名 | 载荷类型 | 触发时机 |
|---|---|---|
| `update:collapsed` | `[collapsed: boolean]` | 点击切换按钮时，载荷为切换后的状态（取反后的布尔值） |
| `toggle` | `[collapsed: boolean]` | 点击切换按钮时，载荷与 `update:collapsed` 一致 |

两个事件独立声明在 `CardEmits` 中，不继承 `BaseEmits`；`onToggle` 内依次 emit，`update:collapsed` 支持父级 `v-model:collapsed` 回写。

### 3.3 Slots

| 名称 | 说明 |
|---|---|
| `default` | 卡片正文内容 |
| `title` | 自定义标题（覆盖 title prop） |
| `extra` | 标题右侧操作区 |

### 3.4 Expose

无。

---

## 4. 行为约束

### 渲染与 DOM

- **B-01** 根元素为 `<div>`，class 含 `vc-card`
- **B-02** `shadow='always'` 时，class 含 `vc-card--shadow-always`
- **B-03** `shadow='hover'` 时，class 含 `vc-card--shadow-hover`
- **B-04** `shadow='never'` 时，class 含 `vc-card--shadow-never`
- **B-05** `border=false` 时，class 含 `vc-card--no-border`
- **B-06** `headerClass` 有值时，头部节点 class 含该值

### 头部

- **B-07** `title` 有值 或 `title` slot 或 `extra` slot 存在时，渲染头部节点（class `vc-card__header`）
- **B-08** 头部内 `title` 有值时，渲染标题文本（class `vc-card__title`）
- **B-09** 提供 `title` slot 时，覆盖 `title` prop 的渲染
- **B-10** 提供 `extra` slot 时，渲染到头部右侧（class `vc-card__extra`）
- **B-11** `title` 无值 且 无 `title` slot 且 无 `extra` slot 时，不渲染头部节点

### 正文

- **B-12** 正文节点 class 含 `vc-card__body`
- **B-13** `bodyStyle` 有值时，正文节点的 style 合并该值
- **B-14** 默认 slot 内容渲染在正文节点内部

### 折叠

- **B-15** 折叠生效条件：`collapsible=true` 且存在头部（B-07 的头部渲染条件成立）
- **B-16** 折叠生效时，头部内渲染切换按钮（class `vc-card__toggle`）
- **B-17** 切换按钮为原生 `<button type="button">`
- **B-18** `collapsed=true` 且折叠生效时，正文节点不渲染
- **B-19** `collapsed=false` 或折叠未生效时，正文节点正常渲染
- **B-20** `collapsed=true` 且折叠生效时，根节点 class 含 `vc-card--collapsed`
- **B-21** 点击切换按钮时依次 emit `update:collapsed` 与 `toggle`，载荷均为取反后的布尔值
- **B-22** 未启用折叠（`collapsible=false`）时不渲染切换按钮

### 分割线

- **B-23** `divider=true` 且存在头部（B-07 条件成立）时，头部节点 class 含 `vc-card__header--divider`
- **B-24** `divider=false`（含默认）时，头部节点不含 `vc-card__header--divider`
- **B-25** 正文折叠不影响分割线：折叠生效时头部节点仍含 `vc-card__header--divider`（跟随头部存在，与正文渲染解耦）

---

## 5. 边界条件与异常

- **E-01** `title` 与 `title` slot 同时传入：slot 优先，title prop 不渲染
- **E-02** `title` 为空字符串：视为无标题（不渲染标题文本节点）
- **E-03** `bodyStyle` 为空对象：不产生额外 style
- **E-04** `shadow` 与 `border` 同时控制：两者独立生效，shadow class 与 no-border class 可并存
- **E-05** 仅 `extra` slot 有内容（无 title）：仍渲染头部节点，标题部分为空
- **E-06** `collapsed=true` 但 `collapsible=false`：折叠不生效，正文渲染，无 `vc-card--collapsed` class，无切换按钮
- **E-07** `collapsible=true` 但无头部（无 `title`、无 `title` slot、无 `extra` slot）：折叠不生效，正文渲染，无切换按钮
- **E-08** 连续点击切换按钮两次：`update:collapsed` 的两次载荷依次为 `true`、`false`
- **E-09** `collapsed=true` 且仅有 `extra` slot（无 title）：头部与切换按钮仍渲染，正文折叠
- **E-10** `divider=true` 但无头部（B-11 条件成立）：不产生任何 divider class，不报错

### 5.1 实现补充

以下是 spec 未展开、但实现中已落地的关键决策：

1. **折叠判定用两个计算属性分层**：`canCollapse = collapsible && hasHeader`、`isCollapsed = canCollapse && collapsed`。"折叠未生效"的三种情况（未启用 / 无头部 / 未折叠）在 `isCollapsed` 里自动归一，模板与根 class 只依赖这一个值，不需要在多处写组合判断。这是 B-18 / B-19 / E-06 / E-07 四条行为共用同一套逻辑的结构基础。
2. **切换按钮放在头部末尾，不包裹 title 与 extra**：extra slot 里常见 `<button>`，若切换按钮包住 title / extra 区域会形成嵌套 button（无效 HTML，浏览器行为不可预期）。三者是头部内的并列节点。
3. **切换按钮内容为空，可访问名只由 `aria-label` 提供（A-06）**：视觉指示（箭头方向）交给样式层，按钮内部不渲染"展开 / 收起"文字，避免屏幕阅读器把内部文本和 `aria-label` 重复播报。
4. **`onToggle` 载荷取 `!props.collapsed` 而非 `!isCollapsed`**：切换按钮只在 `canCollapse=true` 时渲染，可点击状态下 `collapsed` 与 `isCollapsed` 恒等价，取前者语义上直接对应受控 prop；父级通过 `v-model:collapsed` 回写后，下次点击自然取到新值（E-08 的交替载荷由此产生）。
5. **`hasHeader` 与 `headerClass` 的空值判定复用公共 `isNotEmpty`**：`title` 为空字符串时视为无标题（E-02），`headerClass` 为空字符串时不产出空 class 段；不用 `!== undefined` 判定，避免空串误判。
6. **`aria-expanded` 直接绑定布尔**：`:aria-expanded="!isCollapsed"`，Vue 会自动把布尔序列化为字符串 `'true' / 'false'`，与 spec 提示中的 `String(!isCollapsed)` 等价，无需手动转换。
7. **`collapsed` 是纯受控 prop，无内部兜底状态**：与 Switch / Radio 的受控模式一致，组件自身不持有折叠状态，展开 / 收起的真相源在父级；未传 `v-model` 时点击仍会 emit，但视觉不变——这是受控组件的预期行为，不是缺陷。
8. **分割线判定独立为 `isDivider = divider && hasHeader`，与 `isCollapsed` 解耦**：B-25 要求折叠时分割线保留，若把 divider 条件并入 `isCollapsed`（或直接依赖它）会在折叠时丢失 class；`headerClass` 数组里用对象语法条件追加 `vc-card__header--divider`。
9. **样式引入用 `@use '@/styles/variables.scss' as *`**：bare `@use` 会把变量隔离进命名空间（须写 `variables.$color-border`），裸写 `$color-border` 报 `Undefined variable`（sass CLI 实证）；`@import` 已被 sass 弃用（1.80 起告警、3.0 移除）也不采用。`as *` 把模块成员提升为全局名，与既有 `$color-muted` 等写法一致。`variables.scss` 为此新增 `$color-border: #e5e6eb`，组件不硬编码色值。
10. **样式正确性不受 vitest 保护，需人工验证**：vitest 默认不编译 CSS（`css: false`），样式块里的任何错误（含未定义变量）测试都不会红。本轮以 sass CLI 单独编译同款样式实证：变量解析正确、产物为 `border-bottom: 1px solid #e5e6eb`。

### 5.2 避免过度工程

以下场景本阶段明确**不处理**，不需要补测试：

- 不做折叠过渡动画（spec 设计意图已明确"不解决"，视觉层后续补充）
- 不做分割线样式定制（固定 1px 实线 + `$color-border`，粗细 / 颜色 / 虚实配置后续有需求再回改 spec）
- 不做非受控模式（无 `defaultCollapsed` 之类的内部状态兜底）
- 不做正文的懒渲染 / KeepAlive（折叠只是 `v-if` 卸载，无恢复现场需求）
- 不做头部点击整体切换折叠（只有切换按钮触发，spec 未定义头部点击行为）

---

## 6. 可访问性

- **A-01** 卡片根元素 `role="article"`，语义化标记独立内容块 —— 对应 T-18，jsdom 可验证
- **A-02** 标题节点为可读文本，屏幕阅读器可播报 —— 无专门 T 编号，由 T-08（标题文本渲染）间接覆盖；普通文本节点天然可读，无需额外属性
- **A-03** 头部操作区（extra slot）的按钮/链接需有可访问名 —— 原生元素天然支持，由使用方保证，无自动化断言
- **A-04** 切换按钮可访问名：展开态为 `'收起'`，折叠态为 `'展开'` —— 对应 T-30（正例）/ T-31（反例），jsdom 可验证
- **A-05** 切换按钮 `aria-expanded`：展开态 `'true'`，折叠态 `'false'` —— 对应 T-32（正例）/ T-33（反例），jsdom 可验证
- **A-06** 可访问名由 `aria-label` 单独提供，按钮内部不渲染重复可读文本 —— "按钮为空内容"由模板结构保证（实现补充第 3 条），`aria-label` 本身由 T-30 / T-31 验证
- **A-07** 分割线为纯装饰：用 CSS `border-bottom` 实现而非插入 `<hr>` 等 DOM 节点，屏幕阅读器不可见，无 aria 需求 —— 消极行为，无独立 T 编号，由实现方式保证；视觉表现需真机核对

a11y 的静态断言（`role` / `aria-label` / `aria-expanded`）均可在 jsdom 验证；屏幕阅读器的实际播报（含"是否重复播报"A-06 的听感）需真机 + 读屏软件验证，本阶段不做。

---

## 7. 测试用例清单

当前 **37/37 全绿**（`pnpm test -- src/components/card/Card.test.ts`）。

| 编号 | 关联行为 | Given | When | Then | 优先级 | 状态 |
|---|---|---|---|---|---|---|
| T-01 | B-01 | mount | 取根元素 | tagName `DIV`，class 含 `vc-card` | P0 | 全绿 |
| T-02 | B-02 | mount（默认 shadow） | 取 class | 含 `vc-card--shadow-always` | P0 | 全绿 |
| T-03 | B-03 | `{ shadow: 'hover' }` | 取 class | 含 `vc-card--shadow-hover` | P0 | 全绿 |
| T-04 | B-04 | `{ shadow: 'never' }` | 取 class | 含 `vc-card--shadow-never` | P0 | 全绿 |
| T-05 | B-05 | `{ border: false }` | 取 class | 含 `vc-card--no-border` | P1 | 全绿 |
| T-06 | B-06 | `{ headerClass: 'my-header' }`，有 title | 取头部 class | 含 `'my-header'` | P2 | 全绿 |
| T-07 | B-07 | `{ title: '标题' }` | 查找头部 | 存在 `vc-card__header` | P0 | 全绿 |
| T-08 | B-08 | `{ title: '标题' }` | 取标题文本 | 存在 `vc-card__title`，含 `'标题'` | P0 | 全绿 |
| T-09 | B-09 | slots `{ title: '<span>自定义</span>' }` | 取标题内容 | 含 `'自定义'`，不含 title prop 文本 | P1 | 全绿 |
| T-10 | B-10 | slots `{ extra: '<button>更多</button>' }` | 查找 extra | 存在 `vc-card__extra`，含按钮 | P1 | 全绿 |
| T-11 | B-11 | 无 title 无 slots | 查找头部 | 不存在 `vc-card__header` | P0 | 全绿 |
| T-12 | B-12 | mount | 查找正文 | 存在 `vc-card__body` | P0 | 全绿 |
| T-13 | B-13 | `{ bodyStyle: { padding: '20px' } }` | 取正文 style | 含 `padding: 20px` | P1 | 全绿 |
| T-14 | B-14 | slots `{ default: '<p>内容</p>' }` | 取正文内容 | 含 `'内容'` | P0 | 全绿 |
| T-15 | E-01 | `{ title: 'A' }`，slots `{ title: '<span>B</span>' }` | 取标题内容 | 含 `'B'`，不含 `'A'` | P1 | 全绿 |
| T-16 | E-02 | `{ title: '' }` | 查找标题文本 | 不存在 `vc-card__title` | P2 | 全绿 |
| T-17 | E-05 | slots `{ extra: '<button>X</button>' }`，无 title | 查找头部 | 存在头部节点 | P2 | 全绿 |
| T-18 | A-01 | mount | 取根元素 role | 为 `'article'` | P1 | 全绿 |
| T-19 | B-16 | `{ collapsible: true, title: '标题' }` | 查找头部内切换按钮 | 存在 `vc-card__toggle` | P0 | 全绿 |
| T-20 | B-17 | `{ collapsible: true, title: '标题' }` | 取按钮 tagName 与 type | tagName `BUTTON`，type 为 `'button'` | P1 | 全绿 |
| T-21 | B-18 | `{ collapsible: true, collapsed: true, title: '标题' }` | 查找正文 | 不存在 `vc-card__body` | P0 | 全绿 |
| T-22 | B-19 | `{ collapsible: true, collapsed: false, title: '标题' }` | 查找正文 | 存在 `vc-card__body` | P0 | 全绿 |
| T-23 | B-20 | `{ collapsible: true, collapsed: true, title: '标题' }` | 取根元素 class | 含 `vc-card--collapsed` | P1 | 全绿 |
| T-24 | B-21 | `{ collapsible: true, title: '标题' }`，点击切换按钮 | 取 emitted | `update:collapsed` 与 `toggle` 载荷均为 `[true]` | P0 | 全绿 |
| T-25 | B-22 | `{ collapsible: false, title: '标题' }` | 查找切换按钮 | 不存在 `vc-card__toggle` | P1 | 全绿 |
| T-26 | E-06 | `{ collapsible: false, collapsed: true, title: '标题' }` | 查正文与根 class | 正文存在，class 不含 `vc-card--collapsed` | P1 | 全绿 |
| T-27 | E-07 | `{ collapsible: true, collapsed: true }`（无头部） | 查正文与按钮 | 正文存在，无 `vc-card__toggle` | P1 | 全绿 |
| T-28 | E-08 | `{ collapsible: true, title: '标题' }`，连续点击两次 | 取 emitted | `update:collapsed` 两次载荷依次 `true`、`false` | P1 | 全绿 |
| T-29 | E-09 | `{ collapsible: true, collapsed: true }`，slots `{ extra: '<button>X</button>' }` | 查头部与正文 | 存在头部与切换按钮，不存在正文 | P2 | 全绿 |
| T-30 | A-04 | `{ collapsible: true, collapsed: false, title: '标题' }` | 取切换按钮 aria-label | 为 `'收起'` | P1 | 全绿 |
| T-31 | A-04 | `{ collapsible: true, collapsed: true, title: '标题' }` | 取切换按钮 aria-label | 为 `'展开'` | P1 | 全绿 |
| T-32 | A-05 | `{ collapsible: true, collapsed: false, title: '标题' }` | 取切换按钮 aria-expanded | 为 `'true'` | P1 | 全绿 |
| T-33 | A-05 | `{ collapsible: true, collapsed: true, title: '标题' }` | 取切换按钮 aria-expanded | 为 `'false'` | P1 | 全绿 |
| T-34 | B-23 | `{ divider: true, title: '标题' }` | 取头部 class | 含 `vc-card__header--divider` | P0 | 全绿 |
| T-35 | B-24 | `{ title: '标题' }`（默认 divider） | 取头部 class | 不含 `vc-card__header--divider` | P0 | 全绿 |
| T-36 | B-25 | `{ divider: true, collapsible: true, collapsed: true, title: '标题' }` | 取头部 class | 仍含 `vc-card__header--divider` | P1 | 全绿 |
| T-37 | E-10 | `{ divider: true }`（无头部） | 查头部与根 class | 不存在 `vc-card__header`，根 class 不含 `vc-card__header--divider` | P2 | 全绿 |

用例数与 [Card.test.ts](./Card.test.ts) 中的 `it` 数量一致（37 条），逐条可对应。E-03（`bodyStyle` 空对象）与 E-04（shadow 与 border 并存）在 spec 测试表中未列独立 T 编号：E-04 的并存能力由 `cardClass` 中 shadow 段与 border 段互不互斥的拼接方式结构性保证（T-02~T-05 各自验证单侧），E-03 属"无输入无输出"的消极行为，不加测。T-35 / T-37 为反向断言，实现落地前天然绿（默认状态与无头部状态下本就不存在 divider class），用于锁住"默认不含"与"无头部不产生"两个边界，防止实现取巧。

### 7.1 测试注意点

本轮红→绿过程中沉淀的写法坑：

1. **连续点击类用例必须模拟 v-model 回写**：T-28 初版只 mount 不回写，`props.collapsed` 恒为 `false`，两次点击载荷都是 `true`。受控组件的"状态交替"行为，测试侧必须按仓库约定补 `'onUpdate:collapsed'` 回调 + `setProps`（pitfalls 第 1 条），否则红测会把测试缺口误归因为实现缺陷。本轮它是唯一一条测试侧红测。
2. **同根因红测会成组出现**：T-21 / T-29 同为"折叠后正文仍渲染"，根因都是正文节点缺 `v-if="!isCollapsed"`。归因时合并处理，修一行两测同绿；若逐条孤立排查容易在 T-29 的 extra slot 组合上绕弯路。
3. **"折叠未生效"的三个边界断言方向一致**：E-06（未启用）、E-07（无头部）与 B-19（未折叠）都断言"正文存在 + 无 `vc-card--collapsed` + 无切换按钮"，专门防止实现把 `isCollapsed` 简化成裸 `collapsed`——一旦简化，T-26 / T-27 立即翻红。
4. **T-19 用层级选择器锁定按钮归属**：断言 `.vc-card__header .vc-card__toggle` 而非全局 `.vc-card__toggle`，锁住"切换按钮在头部内部"这一结构事实，防止按钮被挪到根节点后测试仍假绿。
5. **条件性 a11y 属性成对写正反例**：A-04 / A-05 各覆盖折叠与展开两侧（T-30 / T-31、T-32 / T-33），延续 Avatar 的经验——只写单侧会放过"无条件输出固定值"的错误实现。
6. **T-29 组合了三个条件**：`collapsible` + `collapsed` + 仅 `extra` slot，一次验证 hasHeader 的 slot 分支、canCollapse 判定与正文折叠三者的叠加行为，是折叠组里覆盖面最宽的组合用例。
7. **样式块完全在测试保护之外**：vitest 默认不编译 CSS（`css: false`），样式里的未定义变量、语法错误一律不红。本轮缺 `@use`、bare `@use` 缺 `as *` 两个错误都是测试绿着漏过的，最后靠 sass CLI 单独编译才暴露。凡改样式，单跑测试不算验证，需 CLI 或真机核对。
8. **红测归因先分清测试侧与实现侧**：本轮折叠组 3 红里，T-28 是测试缺 v-model 回写（测试侧），T-21 / T-29 是正文缺 `v-if`（实现侧）；divider 组 2 红里 T-34 / T-36 是实现缺口、T-35 / T-37 反向断言天然绿。先定性再动手，避免把测试缺口当实现缺陷去"修组件"。

---

## 8. 实现提示

### 8.1 骨架

```html
<div :class="cardClass" role="article">
    <div v-if="hasHeader" :class="headerClass">
        <div class="vc-card__title">
            <slot name="title">{{ title }}</slot>
        </div>
        <div v-if="$slots.extra" class="vc-card__extra">
            <slot name="extra"></slot>
        </div>
        <button
            v-if="canCollapse"
            type="button"
            class="vc-card__toggle"
            :aria-expanded="!isCollapsed"
            :aria-label="isCollapsed ? '展开' : '收起'"
            @click="onToggle"
        ></button>
    </div>
    <div v-if="!isCollapsed" class="vc-card__body" :style="bodyStyle">
        <slot></slot>
    </div>
</div>
```

`canCollapse` / `isCollapsed` 两个计算属性承担全部分支判定；正文与根 class 都只依赖 `isCollapsed`。

### 8.2 关键提示

- 折叠判定分层：`canCollapse = collapsible && hasHeader`，`isCollapsed = canCollapse && collapsed`，三层"未生效"情况自动归一（实现补充第 1 条）。
- 切换按钮放头部末尾、与 title / extra 并列，规避嵌套 button（实现补充第 2 条）。
- `onToggle` 依次 emit `update:collapsed` 与 `toggle`，载荷取 `!props.collapsed`（实现补充第 4 条）。
- `hasHeader` 三个条件（title prop / title slot / extra slot）都用 `isNotEmpty` 判空，一步覆盖 E-02 与 E-05。
- `headerClass` 用条件展开并入头部 class 数组，空字符串不产出空段。
- `cardClass` 里 shadow 段与 border 段是两个独立维度，分别拼接、互不互斥（E-04）。
- 分割线 class 挂在头部节点：`isDivider = divider && hasHeader` 独立计算，与 `isCollapsed` 解耦（B-25）；视觉在 scoped style 中用 `.vc-card__header--divider { border-bottom: 1px solid $color-border; }`，变量经 `@use '@/styles/variables.scss' as *` 引入。

### 8.3 不要做的事

1. **不要把正文的 `v-if` 写成裸 `!collapsed`**：`collapsible=false` 或无头部时正文会被错误隐藏，T-26 / T-27 翻红；必须用归一后的 `isCollapsed`。
2. **不要让切换按钮包裹 title 或 extra**：extra slot 里常有 `<button>`，嵌套 button 是无效 HTML；三者必须是头部内的并列节点。
3. **不要用 `<div role="button">` 做切换按钮**：spec B-17 要求原生 `<button type="button">`，原生元素自带键盘可达性。
4. **不要给切换按钮写内部文字**：可访问名只由 `aria-label` 提供（A-06），内部文本会与 `aria-label` 重复播报；箭头指示交给样式层。
5. **不要用 `!== undefined` 判定 `title` / `headerClass`**：空字符串会被当成有值，E-02 / T-16 破；用公共 `isNotEmpty`。
6. **不要给 `collapsed` 加内部兜底状态**：它是纯受控 prop，真相源在父级；引入内部 ref 会造成受控 / 非受控两套真相，E-08 的交替载荷依赖父级回写。
7. **不要在 `onToggle` 里 emit `isCollapsed` 的取反**：按钮只在折叠生效时可点，`!props.collapsed` 与 `!isCollapsed` 等价，但前者直接对应 prop 语义，回写链路更清晰。
8. **不要省略 `@use` 的 `as *`**：bare `@use` 会把变量隔离进命名空间（须写 `variables.$color-border`），裸写 `$color-border` 编译报 `Undefined variable`；也别用已弃用的 `@import`。
9. **不要把 divider 条件并入 `isCollapsed`**：折叠时分割线必须保留（B-25），并入后 T-36 会红；分割线跟随头部存在，与正文渲染是两个维度。

---

## 9. 完成自查

- [x] 根元素为 `<div>` 且 class 含 `vc-card`（B-01）
- [x] `shadow` 三档分别产出 `vc-card--shadow-always / hover / never`，默认 `always`（B-02 / B-03 / B-04）
- [x] `border=false` 时产出 `vc-card--no-border`，与 shadow class 可并存（B-05 / E-04）
- [x] `headerClass` 有值时并入头部 class，空值不产出空段（B-06）
- [x] 头部渲染条件三选一（title prop / title slot / extra slot），全空时不渲染头部（B-07 / B-11 / E-05）
- [x] `title` slot 覆盖 title prop；title 为空字符串不渲染标题节点（B-09 / E-01 / E-02）
- [x] extra slot 渲染到 `vc-card__extra`（B-10）
- [x] 正文节点 `vc-card__body`，`bodyStyle` 合并到其 style，默认 slot 渲染其中（B-12 / B-13 / B-14）
- [x] 折叠生效条件 = `collapsible` 且有头部，生效时头部内渲染原生 `<button type="button">`（B-15 / B-16 / B-17）
- [x] 折叠生效且 `collapsed=true` 时正文不渲染、根节点含 `vc-card--collapsed`；未生效或未折叠时正文正常（B-18 / B-19 / B-20 / E-06 / E-07 / E-09）
- [x] 点击切换按钮依次 emit `update:collapsed` 与 `toggle`，载荷为取反布尔；连续点击经 v-model 回写后载荷交替（B-21 / E-08）
- [x] 未启用折叠时不渲染切换按钮（B-22）
- [x] 根元素 `role="article"`；切换按钮具备 `aria-label` 与 `aria-expanded`，按钮内容为空（A-01 / A-04 / A-05 / A-06）
- [x] `divider=true` 且有头部时头部 class 含 `vc-card__header--divider`，默认不含（B-23 / B-24）
- [x] 正文折叠不影响分割线 class；无头部时不产生任何 divider class（B-25 / E-10）
- [x] 分割线为纯 CSS `border-bottom` 实现，不插 DOM 节点；变量经 `@use ... as *` 引入，未硬编码色值（A-07）
- [x] 37 条 T 用例全部通过，无跳过
- [x] 全量测试无回归（271 passed / 4 skipped）、`pnpm type-check` 无错误
- [x] 样式已用 sass CLI 单独编译实证（vitest 不覆盖 CSS）；视觉呈现需真机核对
- [x] spec 外偏差已注明：E-03 / E-04 无独立 T 编号的原因已在第 7 节记录；无其他超出 spec 的实现

---

## 10. 变更记录

### 0.0.0 空框架

仅建立组件骨架：`<script setup lang="ts">` + `defineOptions` + `withDefaults(defineProps<CardProps>())` + 根 `<div role="article">` 与头部 / 正文两段结构。

### 0.1.0 首版（折叠能力 + 红→绿收口）

| 决策 | 原因 |
|---|---|
| spec 扩展折叠能力：新增 `collapsible` / `collapsed` props、`update:collapsed` / `toggle` 双 emit、B-15~B-22 / E-06~E-09 / A-04~A-06 / T-19~T-33 | 原 spec 重构方向预留的"若需可折叠卡片"在本轮落地；spec 与实现同步演进 |
| 折叠判定拆为 `canCollapse` / `isCollapsed` 两层计算属性 | "折叠未生效"三种情况归一到一个值，模板不写组合判断；B-18 / B-19 / E-06 / E-07 共用同一逻辑 |
| 切换按钮置于头部末尾、内容为空 | 规避与 extra slot 内 `<button>` 形成嵌套 button；可访问名只由 `aria-label` 提供（A-06），避免重复播报 |
| 正文节点补 `v-if="!isCollapsed"` | 本轮唯一实现侧根因：正文无条件渲染导致 T-21 / T-29 红（折叠后正文仍在）；同时不能简化为裸 `!collapsed`，否则 E-06 / E-07 翻红 |
| T-28 补 `'onUpdate:collapsed'` 回调 + `setProps` 模拟 v-model 回写 | 本轮唯一测试侧根因：受控 prop 无人回写时恒为初始值，两次点击载荷都是 `true`；按仓库既有约定（pitfalls 第 1 条）在测试侧闭环 |
| `onToggle` 载荷取 `!props.collapsed` | 切换按钮仅折叠生效时可点，`collapsed` 与 `isCollapsed` 等价；取前者直接对应受控 prop 语义，回写链路清晰 |
| `hasHeader` / `headerClass` 判空复用公共 `isNotEmpty` | 覆盖空字符串场景（E-02），避免 `!== undefined` 的空串误判 |

### 0.2.0 divider 分割线扩展

| 决策 | 原因 |
|---|---|
| spec 续号扩展 `divider`：B-23~B-25 / E-10 / A-07 / T-34~T-37 | 落地 spec 重构方向预留项；两个设计分叉由用户拍板——默认 `false` 保持向后兼容（显式开启），折叠不隐藏分割线（class 跟随头部、不闪变） |
| 分割线判定独立为 `isDivider = divider && hasHeader` 计算属性 | 与 `isCollapsed` 解耦：B-25 要求折叠时分割线保留，并入折叠判定会让 T-36 红；`headerClass` 数组用对象语法条件追加 |
| `variables.scss` 新增 `$color-border: #e5e6eb` | 边框色全局化，与既有 Arco 系色板同族；组件不硬编码色值（项目约定：全局变量集中在 variables.scss） |
| 样式引入用 `@use '@/styles/variables.scss' as *` | bare `@use` 命名空间隔离导致 `Undefined variable`（sass CLI 实证报错）；`@import` 已被 sass 弃用（1.80 告警、3.0 移除）不采用。Card 与 Checkbox 两处同步修正 |
| Card.vue 新增 `<style scoped lang="scss">` 块 | 分割线视觉层落地（此前组件无样式，视觉由 Badge / Checkbox 先例确立"组件内 scoped style"模式） |
| 明确"样式不在测试保护内"并记录验证手段 | vitest 默认不编译 CSS，样式错误测试不红；本轮以 sass CLI 单独编译实证变量解析与产物，真机视觉核对列入人工项 |
