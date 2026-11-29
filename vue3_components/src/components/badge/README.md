# VcBadge 组件归档

## 1. 元数据

| 字段 | 值 |
|---|---|
| 组件名 | `VcBadge` |
| 分类 | 数据展示 |
| 所属阶段 | Stage-3 |
| 组件文件 | [./Badge.vue](./Badge.vue) |
| Props 定义 | [./BadgeProps.ts](./BadgeProps.ts) |
| 测试文件 | [./Badge.test.ts](./Badge.test.ts) |
| 规格文档 | [../../../docs/stage-3-display/Badge.spec.md](../../../docs/stage-3-display/Badge.spec.md) |
| 依赖组件 | 无 |
| 测试状态 | 17 passed / 1 skipped（18 total） |

---

## 2. 设计意图

提供数值标记或状态小圆点，用于在元素右上角显示未读数、新消息提示或状态点。支持类型色（`primary` / `success` / `warning` / `danger` / `info`）、数值封顶（`max`）、零值显隐（`showZero`）、纯圆点模式（`dot`）。

**不解决**：下拉通知列表（留给通知组件）、复杂徽章动画。

**与同类标记组件的差异**：`Badge` 表达"数量/状态提示"且常附着在主体元素右上角（绝对定位）；`Tag` 表达"分类标签"且是独立的内容块，可关闭、可自定义背景色、有多种视觉风格。

---

## 3. API 规格

### 3.1 Props

| 名称 | 类型 | 默认值 | 必填 | 行为说明 |
|---|---|---|---|---|
| `value` | `string \| number` | - | 否 | 标记内容（数字或文本） |
| `max` | `number` | - | 否 | 数值封顶，超过显示 `{max}+`（仅对数字生效） |
| `hidden` | `boolean` | `false` | 否 | 是否隐藏徽章 |
| `dot` | `boolean` | `false` | 否 | 只显示圆点，忽略 value |
| `type` | `'primary' \| 'success' \| 'warning' \| 'danger' \| 'info'` | `'danger'` | 否 | 类型色 |
| `showZero` | `boolean` | `false` | 否 | value 为 0 时是否显示（默认不显示） |

`value` 在实现中未设默认值（保持 `undefined`），与 spec 的"默认 - / 必填 否"一致。`withDefaults` 只声明了 `hidden`、`dot`、`type`、`showZero` 四个默认值。

### 3.2 Emits

无。

### 3.3 Slots

| 名称 | 说明 |
|---|---|
| `default` | 徽章所附着的主体内容 |
| `value` | 自定义徽章内容（覆盖 value prop） |

### 3.4 Expose

无。

---

## 4. 行为约束

### 渲染与 DOM

- **B-01** 根元素为 `<span>`，class 含 `vc-badge`
- **B-02** 默认 slot 内容渲染在根元素内部
- **B-03** 徽章标记节点 class 含 `vc-badge__content`，且 class 含 `vc-badge__content--{type}`

### 显示规则

- **B-04** `dot=true` 时，只渲染圆点（class `vc-badge__content--dot`），不显示 value 文本
- **B-05** `hidden=true` 时，不渲染徽章标记节点
- **B-06** `value` 为数字 0 且 `showZero=false` 时，不渲染徽章标记节点
- **B-07** `value` 为数字且 `max` 有值且 `value > max` 时，显示 `{max}+`（如 `max=99`，`value=100` 显示 `99+`）
- **B-08** `value` 为字符串时，直接显示该字符串，`max` 不生效

### 位置

- **B-09** 徽章标记位于主体内容右上角（绝对定位，CSS 控制）

### 自定义内容

- **B-10** 提供 `value` slot 时，覆盖 `value` prop 的渲染内容

---

## 5. 边界条件与异常

- **E-01** `dot=true` 且 `value` 有值：仍只显示圆点，忽略 value
- **E-02** `value` 为 `undefined` / `null` 且 `dot=false`：不渲染徽章标记
- **E-03** `max` 为 0 或负数：`max` 规则不生效，直接显示 value
- **E-04** `value` 为负数：直接显示该负数（不应用 max 规则）
- **E-05** 默认 slot 为空：仍渲染根元素，徽章标记正常显示（无主体内容场景）

### 5.1 实现补充

以下是红→绿过程中确认的非显然决策：

1. **`value` 必须是可选 prop**：spec 第 3 节写的是"必填 否"，初版误写为必填，触发 TS2322 类型报错 + Vue prop 警告。改为 `value?: string | number` 后与 spec 对齐。
2. **`hidden` 是渲染开关而非 class**：初版在 `contentClass` 里加了 `{ 'vc-badge__content--hidden': props.hidden }`，但 B-05 规定 hidden 时不渲染节点（不是渲染后隐藏），应走 `v-if` 分支。`showBadge` 计算属性前缀加 `!props.hidden` 即可。
3. **`hasValue` 判定兜住所有 `value` 相关分支**：`showBadge` 内部先算 `hasValue = props.value !== undefined && props.value !== null`，再用 `hasValue && (props.showZero || props.value !== 0)`。原写法漏掉括号导致 `&&` 优先级高于 `||`，`value !== 0` 未被 `hasValue` 兜住，`value=undefined` 时仍渲染（T-12 红）。
4. **`displayValue` 的 `typeof value === 'number'` 守卫**：max 规则只对数字生效。不加 typeof 检查时，字符串 `'100'` 与数字 `99` 的比较会产生隐式类型转换。同时 `max > 0` 前置条件确保 `max=0` 或负数时跳过 max 分支（E-03）。
5. **根元素需 `position: relative`**：B-09 要求徽章绝对定位到右上角，根元素 `.vc-badge` 必须提供定位参照（`position: relative`），否则 `position: absolute` 的徽章会相对整个 viewport 定位。

### 5.2 避免过度工程

以下场景本阶段明确**不处理**，不需要补测试：

- 不做 `dot` 模式下的尺寸调整（圆点视觉由 `vc-badge__content--dot` class 对应的 CSS 控制，不在 JS 层计算）
- 不做 `type` 为非法字符串时的兜底校验（类型层已用 `BadgeType` union 约束）
- 不做徽章的渐变/动画扩展（spec 已明确"不解决复杂徽章动画"）

---

## 6. 可访问性

- **A-01** 徽章标记节点带 `role="status"`，让屏幕阅读器播报数量 —— 对应 T-16，jsdom 可验证
- **A-02** 数值徽章的文本内容为可读数字或 `max+` 文本 —— 无专门 T 编号，已通过 T-07（max 封顶显示 `99+`）与 T-08（字符串直接显示）隐式覆盖
- **A-03** `dot` 模式下，徽章节点带 `aria-label`，值为 `'有新消息'` —— 对应 T-17，jsdom 可验证

B-09 的绝对定位由 scoped CSS 承担（`.vc-badge { position: relative }` + `.vc-badge__content { position: absolute; top: 0; right: 0 }`），jsdom 不加载 SFC scoped 样式，无法自动化验证视觉定位效果，需在真机浏览器中人工核对徽章是否准确出现在主体内容右上角。

---

## 7. 测试用例清单

当前 **17 passed / 1 skipped（18 total）**（`pnpm test -- src/components/badge/Badge.test.ts`）。

| 编号 | 关联行为 | Given | When | Then | 优先级 | 状态 |
|---|---|---|---|---|---|---|
| T-01 | B-01 | mount `{ value: 0 }` | 取根元素 | tagName `SPAN`，class 含 `vc-badge` | P0 | 全绿 |
| T-02 | B-02 | slot 文本 `'消息'` | 取根元素文本 | 含 `'消息'` | P0 | 全绿 |
| T-03 | B-03 | `{ value: 5 }` | 查找徽章节点 | 存在 `vc-badge__content`，含 `vc-badge__content--danger` | P0 | 全绿 |
| T-04 | B-04 | `{ dot: true, value: 5 }` | 查找徽章节点 | 含 `vc-badge__content--dot`，文本不含 `'5'` | P0 | 全绿 |
| T-05 | B-05 | `{ value: 5, hidden: true }` | 查找徽章节点 | 不存在 | P0 | 全绿 |
| T-06 | B-06 | `{ value: 0, showZero: false }` | 查找徽章节点 | 不存在 | P0 | 全绿 |
| T-07 | B-07 | `{ value: 100, max: 99 }` | 取徽章文本 | 为 `'99+'` | P0 | 全绿 |
| T-08 | B-08 | `{ value: 'new' }` | 取徽章文本 | 为 `'new'` | P1 | 全绿 |
| T-09 | B-09 | mount | 定位徽章节点 | 通过 scoped CSS 实现绝对定位至右上角 | P2 | 人工核对 |
| T-10 | B-10 | slot value `'自定义'` | 取徽章文本 | 为 `'自定义'` | P1 | 全绿 |
| T-11 | E-01 | `{ dot: true, value: 5 }` | 取徽章文本 | 不含 `'5'` | P1 | 全绿 |
| T-12 | E-02 | `{ value: undefined, dot: false }` | 查找徽章节点 | 不存在 | P1 | 全绿 |
| T-13 | E-03 | `{ value: 5, max: 0 }` | 取徽章文本 | 为 `'5'` | P2 | 全绿 |
| T-14 | E-04 | `{ value: -3, max: 99 }` | 取徽章文本 | 为 `'-3'` | P2 | 全绿 |
| T-15 | B-06 | `{ value: 0, showZero: true }` | 查找徽章节点 | 存在，文本为 `'0'` | P1 | 全绿 |
| T-16 | A-01 | `{ value: 5 }` | 取徽章节点 role | 为 `'status'` | P1 | 全绿 |
| T-17 | A-03 | `{ dot: true, value: 5 }` | 取徽章节点 aria-label | 为 `'有新消息'` | P2 | 全绿 |
| T-18 | B-04 / E-02 | `{ dot: true, value: 0 }` | 查找徽章节点 | 存在，class 含 `vc-badge__content--dot`，文本不含 `'0'` | P1 | 全绿 |

用例数与 [Badge.test.ts](./Badge.test.ts) 中的 `it` 数量一致（18 条），逐条可对应。T-18 为本轮补测，关联 B-04 与 E-02 的交集场景（dot 模式下 value=0 仍渲染圆点）。A-02 无专门 T 编号，已通过 T-07 / T-08 隐式覆盖。

### 7.1 测试注意点

本轮红→绿过程中沉淀的写法坑：

1. **jsdom 不加载 SFC scoped CSS**：T-09 原断言 `attributes('style').toContain('position: absolute')` 永远拿不到 scoped 样式值（返回 `undefined`）。改为 `.skip()` 并标注需真机浏览器核对。Tag 组件类似的 style 断言（T-07 断 `background-color`）能过是因为它写的是**内联 style**（`:style="tagStyle"`），不是 scoped CSS。
2. **`&&` 与 `||` 优先级坑**：`showBadge` 内部 `props.dot || (hasValue && props.showZero || props.value !== 0)` 里 `&&` 先于 `||` 执行，导致 `props.value !== 0` 这一段脱离了 `hasValue` 的守卫。加括号改成 `(hasValue && (props.showZero || props.value !== 0))` 才对。
3. **`value` prop 必须可选**：写 `mount(VcBadge, { props: {} })` 或 `props: { value: undefined }` 时，必填 prop 会触发 Vue 警告 + TS2322。spec 的"必填 否"不能在实现里搞错。
4. **补测 T-18 覆盖交集场景**：T-04 测 `dot=true + value=5`，T-06 测 `value=0 + showZero=false`，但两者交集 `dot=true + value=0` 没覆盖过，`displayValue` 返回空串的分支只在 dot=true 时才进，独立测试确保不被后续改动误伤。

---

## 8. 实现提示

### 8.1 骨架

```html
<span class="vc-badge">
    <slot></slot>
    <span
        v-if="showBadge"
        :class="contentClass"
        role="status"
        :aria-label="dot ? '有新消息' : undefined"
    >
        <slot name="value">{{ displayValue }}</slot>
    </span>
</span>
```

根元素 `.vc-badge` 提供定位参照（scoped CSS 中 `position: relative`），徽章节点 `.vc-badge__content` 通过 scoped CSS 承担绝对定位（`position: absolute; top: 0; right: 0`）。

### 8.2 关键提示

- `showBadge` 是三层判定的与链：`!hidden && (dot || 数值判定)`，数值判定内部先算 `hasValue` 再判断零值显隐。整个表达式的括号不能省略，`&&` 与 `||` 的组合需要显式分组。
- `displayValue` 的 max 分支用 `typeof props.value === 'number'` + `props.max > 0` 双重守卫，确保字符串值与 `max <= 0` 都走不到 max 分支。
- `contentClass` 数组里 `vc-badge__content--${props.type}` 直接拼字符串，type 枚举已约束合法值范围，无需额外判空。dot 修饰符用对象语法 `{ 'vc-badge__content--dot': props.dot }`。
- `aria-label` 用三元表达式写在模板上：dot 模式返回 `'有新消息'`，非 dot 模式返回 `undefined`（Vue 会自动移除属性，不会渲染空 aria-label）。

### 8.3 不要做的事

1. **不要把 `hidden` 当成 class 来控制**：`hidden` 是渲染开关，徽章节点直接 `v-if="showBadge"` 即可。不要在 `contentClass` 里加 `vc-badge__content--hidden` 再用 CSS `display: none`——这会让 T-05 断言"节点不存在"失败，也与 spec B-05 的"不渲染"措辞矛盾。
2. **不要漏掉 `hasValue` 的括号**：`showBadge` 里的数值判定必须是 `hasValue && (showZero || value !== 0)`，不能写成 `hasValue && showZero || value !== 0`。后者 `&&` 先算，`value !== 0` 脱离 `hasValue` 守卫，会让 `value=undefined` 仍渲染（T-12 红）。
3. **不要在 `displayValue` 的 max 分支省略 `typeof` 检查**：`'100' > 99` 在 JS 里是隐式类型转换，结果可能非预期。加 `typeof props.value === 'number'` 守卫只让数字走到 max 逻辑。
4. **不要把 `position: absolute` 写在根元素或漏掉根元素的 `position: relative`**：根元素 `.vc-badge` 必须是定位上下文。徽章节点的 `position: absolute` 若缺少参照，会相对 viewport 定位而非主体内容右上角。
5. **不要在 `value` prop 上设必填**：spec 明确"必填 否"，且 `dot=true` 场景下完全不关心 value 值，应该允许不传 value。

---

## 9. 完成自查

- [x] 根元素为 `<span>` 且 class 含 `vc-badge`（B-01）
- [x] 默认 slot 渲染在根元素内部（B-02）
- [x] 徽章节点含 `vc-badge__content` 与 `vc-badge__content--{type}`（B-03）
- [x] dot 模式只渲染圆点且不显示 value 文本（B-04 / E-01 / T-18）
- [x] `hidden=true` 不渲染徽章节点，通过 `v-if` 而非 CSS class（B-05）
- [x] `value=0` 且 `showZero=false` 不渲染，`showZero=true` 渲染显示 `0`（B-06 / T-15）
- [x] `max` 封顶规则：仅对数字生效、需 `max > 0`、超过显示 `{max}+`（B-07 / E-03 / E-04）
- [x] 字符串 value 直接显示，max 不生效（B-08）
- [x] 徽章绝对定位至主体右上角，根元素 `position: relative` 提供参照；B-09 由 scoped CSS 实现，jsdom 无法自动验证，已标注为人工核对（B-09 / T-09）
- [x] `value` slot 覆盖 value prop（B-10）
- [x] `value` 为 `undefined` / `null` 且非 dot 模式时不渲染（E-02 / T-12）
- [x] 徽章节点 `role="status"`（A-01）、dot 模式 `aria-label="有新消息"`（A-03）
- [x] 17 条 T 用例通过、1 条跳过（T-09 人工核对），与 spec 测试表数量一致
- [x] 全量测试无回归、`pnpm type-check` 无错误
- [x] 超出 spec 的实现：无（实现与 spec 完全对齐）
- [x] 未擅自回改 spec 文件，偏差仅在本文档记录

---

## 10. 变更记录

### 0.0.0 空框架

仅建立组件骨架：`<script setup lang="ts">` + `defineOptions({ name: 'VcBadge' })` + `withDefaults(defineProps<BadgeProps>())` + 根 `<span>` 含默认 slot 与条件渲染的徽章节点。

### 0.1.0 首版（本轮红→绿修复）

| 决策 | 原因 |
|---|---|
| `value` prop 从必填改为可选 `value?: string \| number` | spec 写的是"必填 否"，初版误写必填触发 TS2322 + Vue prop 警告 |
| `contentClass` 删掉 `vc-badge__content--hidden` 项 | hidden 是渲染开关走 `v-if`，不是渲染后通过 CSS 隐藏；T-05 断言节点不存在 |
| `showBadge` 加 `!props.hidden` 前缀 | 原计算属性未判断 hidden，T-05 红 |
| `showBadge` 括号显式分组 `hasValue && (showZero \|\| value !== 0)` | `&&` 优先级高于 `\|\|`，原写法 `value !== 0` 脱离 `hasValue` 守卫，`value=undefined` 仍渲染，T-12 红 |
| `displayValue` 补 dot 空串分支 | dot=true 时不能显示 value 文本，原写法直接返回 `props.value`，T-04 红 |
| `displayValue` 补 max 封顶分支 + `typeof value === 'number'` 守卫 | value=100,max=99 时原写法返回 `100`，T-07 红；同时 typeof 防止字符串值隐式转换、`max > 0` 防止 max=0 时误触发 |
| Badge.vue 末尾补 scoped CSS（根元素 `position: relative` + 徽章节点绝对定位） | B-09 功能本身是空的，之前只有模板没有样式；必须有定位参照才能让 `position: absolute` 生效 |
| T-09 改为 `it.skip()` + 注释说明 jsdom 限制 | jsdom 不加载 SFC scoped CSS，`attributes('style')` 永远拿不到绝对定位样式；Tag 的 style 断言能过是因为它用内联 style |
| T-18 补测 `dot=true + value=0` 交集场景 | 覆盖 B-04 / E-02 的交集，`displayValue` 空串分支的边界保护 |
