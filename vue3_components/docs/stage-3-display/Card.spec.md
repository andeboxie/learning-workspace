# Card 组件规格

## 元数据

| 字段 | 值 |
|---|---|
| 组件名 | `VcCard` |
| 分类 | 数据展示 |
| 所属阶段 | Stage-3 |
| 依赖组件 | 无 |
| 文件位置 | `src/components/card/Card.vue` |
| 测试文件 | `src/components/card/Card.test.ts` |

---

## 设计意图

提供内容容器，将相关信息分组展示，支持标题、操作区、正文区域、折叠与头部分割线。常用于卡片列表、仪表盘、详情摘要等场景。

**不解决**：卡片网格布局（留给 Layout / Grid）、卡片内嵌表单（Form 已覆盖）、折叠过渡动画（视觉层后续补充）、分割线样式定制（固定 1px 实线 + 全局边框色，不做粗细 / 颜色 / 虚实配置）。

---

## API 规格

### Props

| 名称 | 类型 | 默认值 | 必填 | 行为说明 |
|---|---|---|---|---|
| `title` | `string` | - | 否 | 卡片标题 |
| `shadow` | `'always' \| 'hover' \| 'never'` | `'always'` | 否 | 阴影模式 |
| `border` | `boolean` | `true` | 否 | 是否显示边框 |
| `bodyStyle` | `Record<string, string \| number>` | - | 否 | 正文区域的 style |
| `headerClass` | `string` | - | 否 | 头部额外 class |
| `collapsible` | `boolean` | `false` | 否 | 是否启用折叠能力；为 true 且存在头部时渲染切换按钮 |
| `collapsed` | `boolean` | `false` | 否 | 折叠状态，配合 `v-model:collapsed` 使用 |
| `divider` | `boolean` | `false` | 否 | 是否显示头部与正文之间的分割线；为 true 且存在头部时，头部节点 class 含 `vc-card__header--divider` |

### Emits

| 名称 | 载荷 | 触发时机 |
|---|---|---|
| `update:collapsed` | `[value: boolean]` | 点击切换按钮时，载荷为切换后的状态 |
| `toggle` | `[collapsed: boolean]` | 点击切换按钮时，载荷与 `update:collapsed` 一致 |

### Slots

| 名称 | 说明 |
|---|---|
| `default` | 卡片正文内容 |
| `title` | 自定义标题（覆盖 title prop） |
| `extra` | 标题右侧操作区 |

### Expose

无。

---

## 行为约束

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

## 边界条件与异常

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

---

## 可访问性（a11y）

- **A-01** 卡片根元素可加 `role="article"`，语义化标记独立内容块
- **A-02** 标题节点为可读文本，屏幕阅读器可播报
- **A-03** 头部操作区（extra slot）的按钮/链接需有可访问名（原生元素天然支持）
- **A-04** 切换按钮需提供可访问名：展开态（未折叠）为 `'收起'`，折叠态为 `'展开'`
- **A-05** 切换按钮需提供 `aria-expanded`：展开态为 `'true'`，折叠态为 `'false'`
- **A-06** 切换按钮的可访问名由 `aria-label` 单独提供，按钮内部不渲染重复的可读文本
- **A-07** 分割线为纯装饰：用 CSS `border-bottom` 实现而非插入 `<hr>` 等 DOM 节点，屏幕阅读器不可见，无 aria 需求

---

## 测试用例清单

| 编号 | 关联行为 | Given | When | Then | 优先级 |
|---|---|---|---|---|---|
| T-01 | B-01 | mount | 取根元素 | tagName `DIV`，class 含 `vc-card` | P0 |
| T-02 | B-02 | mount（默认 shadow） | 取 class | 含 `vc-card--shadow-always` | P0 |
| T-03 | B-03 | `{ shadow: 'hover' }` | 取 class | 含 `vc-card--shadow-hover` | P0 |
| T-04 | B-04 | `{ shadow: 'never' }` | 取 class | 含 `vc-card--shadow-never` | P0 |
| T-05 | B-05 | `{ border: false }` | 取 class | 含 `vc-card--no-border` | P1 |
| T-06 | B-06 | `{ headerClass: 'my-header' }`，有 title | 取头部 class | 含 `'my-header'` | P2 |
| T-07 | B-07 | `{ title: '标题' }` | 查找头部 | 存在 `vc-card__header` | P0 |
| T-08 | B-08 | `{ title: '标题' }` | 取标题文本 | 存在 `vc-card__title`，含 `'标题'` | P0 |
| T-09 | B-09 | slots `{ title: '<span>自定义</span>' }` | 取标题内容 | 含 `'自定义'`，不含 title prop 文本 | P1 |
| T-10 | B-10 | slots `{ extra: '<button>更多</button>' }` | 查找 extra | 存在 `vc-card__extra`，含按钮 | P1 |
| T-11 | B-11 | 无 title 无 slots | 查找头部 | 不存在 `vc-card__header` | P0 |
| T-12 | B-12 | mount | 查找正文 | 存在 `vc-card__body` | P0 |
| T-13 | B-13 | `{ bodyStyle: { padding: '20px' } }` | 取正文 style | 含 `padding: 20px` | P1 |
| T-14 | B-14 | slots `{ default: '<p>内容</p>' }` | 取正文内容 | 含 `'内容'` | P0 |
| T-15 | E-01 | `{ title: 'A' }`，slots `{ title: '<span>B</span>' }` | 取标题内容 | 含 `'B'`，不含 `'A'` | P1 |
| T-16 | E-02 | `{ title: '' }` | 查找标题文本 | 不存在 `vc-card__title` | P2 |
| T-17 | E-05 | slots `{ extra: '<button>X</button>' }`，无 title | 查找头部 | 存在头部节点 | P2 |
| T-18 | A-01 | mount | 取根元素 role | 为 `'article'` | P1 |
| T-19 | B-16 | `{ collapsible: true, title: '标题' }` | 查找头部内切换按钮 | 存在 `vc-card__toggle` | P0 |
| T-20 | B-17 | `{ collapsible: true, title: '标题' }` | 取按钮 tagName 与 type | tagName `BUTTON`，type 为 `'button'` | P1 |
| T-21 | B-18 | `{ collapsible: true, collapsed: true, title: '标题' }` | 查找正文 | 不存在 `vc-card__body` | P0 |
| T-22 | B-19 | `{ collapsible: true, collapsed: false, title: '标题' }` | 查找正文 | 存在 `vc-card__body` | P0 |
| T-23 | B-20 | `{ collapsible: true, collapsed: true, title: '标题' }` | 取根元素 class | 含 `vc-card--collapsed` | P1 |
| T-24 | B-21 | `{ collapsible: true, title: '标题' }`，点击切换按钮 | 取 emitted | `update:collapsed` 与 `toggle` 载荷均为 `[true]` | P0 |
| T-25 | B-22 | `{ collapsible: false, title: '标题' }` | 查找切换按钮 | 不存在 `vc-card__toggle` | P1 |
| T-26 | E-06 | `{ collapsible: false, collapsed: true, title: '标题' }` | 查正文与根 class | 正文存在，class 不含 `vc-card--collapsed` | P1 |
| T-27 | E-07 | `{ collapsible: true, collapsed: true }`（无头部） | 查正文与按钮 | 正文存在，无 `vc-card__toggle` | P1 |
| T-28 | E-08 | `{ collapsible: true, title: '标题' }`，连续点击两次 | 取 emitted | `update:collapsed` 两次载荷依次 `true`、`false` | P1 |
| T-29 | E-09 | `{ collapsible: true, collapsed: true }`，slots `{ extra: '<button>X</button>' }` | 查头部与正文 | 存在头部与切换按钮，不存在正文 | P2 |
| T-30 | A-04 | `{ collapsible: true, collapsed: false, title: '标题' }` | 取切换按钮 aria-label | 为 `'收起'` | P1 |
| T-31 | A-04 | `{ collapsible: true, collapsed: true, title: '标题' }` | 取切换按钮 aria-label | 为 `'展开'` | P1 |
| T-32 | A-05 | `{ collapsible: true, collapsed: false, title: '标题' }` | 取切换按钮 aria-expanded | 为 `'true'` | P1 |
| T-33 | A-05 | `{ collapsible: true, collapsed: true, title: '标题' }` | 取切换按钮 aria-expanded | 为 `'false'` | P1 |
| T-34 | B-23 | `{ divider: true, title: '标题' }` | 取头部 class | 含 `vc-card__header--divider` | P0 |
| T-35 | B-24 | `{ title: '标题' }`（默认 divider） | 取头部 class | 不含 `vc-card__header--divider` | P0 |
| T-36 | B-25 | `{ divider: true, collapsible: true, collapsed: true, title: '标题' }` | 取头部 class | 仍含 `vc-card__header--divider` | P1 |
| T-37 | E-10 | `{ divider: true }`（无头部） | 查头部与根 class | 不存在 `vc-card__header`，根 class 不含 `vc-card__header--divider` | P2 |

---

## 实现提示

### 1. 结构

```html
<div class="vc-card" :class="cardClass" role="article">
    <div
        v-if="hasHeader"
        class="vc-card__header"
        :class="headerClass"
    >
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
            :aria-expanded="String(!isCollapsed)"
            :aria-label="isCollapsed ? '展开' : '收起'"
            @click="onToggle"
        ></button>
    </div>
    <div v-if="!isCollapsed" class="vc-card__body" :style="bodyStyle">
        <slot></slot>
    </div>
</div>
```

### 2. 关键提示

- `hasHeader` = `title` 有值 或 `title` slot 存在 或 `extra` slot 存在
- `title` slot 优先级高于 `title` prop：slot 存在时 title prop 不渲染
- `shadow` 与 `border` 是独立维度，class 可并存
- `bodyStyle` 直接绑定到正文节点的 `:style`，Vue 会自动合并
- 头部节点的 class 合并 `vc-card__header` 与 `headerClass`
- 折叠用两个计算属性分层：`canCollapse = collapsible && hasHeader`，`isCollapsed = canCollapse && collapsed`。这样"折叠未生效"的三种情况（未启用 / 无头部 / 未折叠）自动归一，不用在模板里写多处判断
- 切换按钮放在头部末尾，不包裹 title 与 extra：避免与 extra slot 里的 button 形成嵌套 button
- 切换按钮内容为空，视觉指示（箭头）交给样式层，可访问名只由 `aria-label` 提供（A-06）
- `onToggle` 的载荷取 `!collapsed`：折叠生效时 `collapsed` 与 `isCollapsed` 等价，取前者不影响结果，且语义上直接对应 prop
- 分割线的 class 条件是 `divider && hasHeader`，独立于折叠判定（不并入 `isCollapsed`）：B-25 要求折叠时分割线保留；在头部 class 数组里用对象语法条件追加即可
- 分割线视觉由 scoped style 提供：`.vc-card__header--divider { border-bottom: 1px solid $color-border; }`；需先在 `src/styles/variables.scss` 补全局变量 `$color-border`（如 `#e5e6eb`），组件通过 `@use` 引入，不在组件内硬编码色值（A-07：纯 CSS 实现，不插 DOM 节点）

### 3. 重构方向

- 折叠过渡动画与分割线粗细 / 虚实 / 颜色定制：视觉层后续补充，当前不做
- 头部整体点击切换折叠：spec 未定义，若要做先回改 spec
