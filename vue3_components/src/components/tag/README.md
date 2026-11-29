# VcTag 组件归档

## 1. 元数据

| 字段 | 值 |
|---|---|
| 组件名 | `VcTag` |
| 分类 | 数据展示 |
| 所属阶段 | Stage-3 |
| 组件文件 | [./Tag.vue](./Tag.vue) |
| Props 定义 | [./TagProps.ts](./TagProps.ts) |
| Emits 定义 | [../../emits/TagEmits.ts](../../emits/TagEmits.ts) |
| 测试文件 | [./Tag.test.ts](./Tag.test.ts) |
| 规格文档 | [../../../docs/stage-3-display/Tag.spec.md](../../../docs/stage-3-display/Tag.spec.md) |
| 依赖组件 | 无 |
| 测试状态 | 15/15 全绿 |

---

## 2. 设计意图

提供紧凑的标签标记，用于对事物分类或打标记。支持类型色（`primary` / `success` / `warning` / `danger` / `info`）、可关闭、自定义背景色、三种视觉风格（`light` / `dark` / `plain`）、圆角与三档尺寸。

**不解决**：可编辑标签（动态增删，留给组件库后续迭代）、Tag 选择器（`Select` 的下拉选项已覆盖选中场景）。

**与同类标记组件的差异**：`Badge` 表达"数量/状态提示"且常附着在主体元素右上角；`Tag` 表达"分类标签"且是独立的内容块，可关闭、可自定义背景色。

---

## 3. API 规格

### 3.1 Props

| 名称 | 类型 | 默认值 | 必填 | 行为说明 |
|---|---|---|---|---|
| `type` | `'primary' \| 'success' \| 'warning' \| 'danger' \| 'info'` | `'info'` | 否 | 类型色 |
| `closable` | `boolean` | `false` | 否 | 是否可关闭（显示关闭按钮） |
| `color` | `string` | - | 否 | 自定义背景色（覆盖 type 色值） |
| `effect` | `'dark' \| 'light' \| 'plain'` | `'light'` | 否 | 视觉风格：实色 / 浅底 / 描边 |
| `round` | `boolean` | `false` | 否 | 圆角样式 |
| `size` | `'small' \| 'medium' \| 'large'` | `'medium'` | 否 | 尺寸 |
| `disabled` | `boolean` | `false` | 否 | 禁用，不可关闭 |

`color` 在实现中未设默认值（保持 `undefined`），与 spec 的"默认 -"一致；判空统一用 `!props.color`，对 `undefined` 与 `''` 行为相同。

### 3.2 Emits

| 事件名 | 载荷类型 | 触发时机 |
|---|---|---|
| `close` | `event?: MouseEvent` | 点击关闭按钮时（`disabled=true` 时不触发） |

载荷在实现中声明为**可选**（`event?`），见 5.1。

### 3.3 Slots

| 名称 | 说明 | 来源 |
|---|---|---|
| `default` | 标签文本内容 | spec |
| `icon` | 标签前置图标 | **spec 之外的实现补充**，见 5.1 与第 9 节 |

### 3.4 Expose

无。

---

## 4. 行为约束

### 渲染与 DOM

- **B-01** 根元素为 `<span>`，class 含 `vc-tag`
- **B-02** `type` 非默认时，class 含 `vc-tag--{type}`（如 `vc-tag--success`）
- **B-03** `effect` 非默认时，class 含 `vc-tag--{effect}`（如 `vc-tag--plain`）
- **B-04** `round=true` 时，class 含 `vc-tag--round`
- **B-05** `size` 非默认时，class 含 `vc-tag--{size}`（如 `vc-tag--small`）
- **B-06** `disabled=true` 时，class 含 `vc-tag--disabled`

### 自定义颜色

- **B-07** `color` 有值时，根元素 `style.backgroundColor` 为该值，且不再添加 type 色的 class

### 关闭

- **B-08** `closable=true` 时，渲染关闭按钮（class `vc-tag__close`），按钮为可点击元素
- **B-09** `closable=false` 时，不渲染关闭按钮
- **B-10** 点击关闭按钮时，触发 `close` 事件
- **B-11** `disabled=true` 时，点击关闭按钮不触发 `close` 事件

### 内容

- **B-12** 默认 slot 内容渲染在根元素内部

---

## 5. 边界条件与异常

- **E-01** `color` 与 `type` 同时传入：`color` 优先，type 色的 class 不添加
- **E-02** `closable=true` 且 `disabled=true`：仍渲染关闭按钮，但点击不触发事件
- **E-03** 默认 slot 为空：渲染一个空的标签框，不报错
- **E-04** `effect` 与 `color` 同时传入：`color` 只控制背景色，effect 的 class 仍添加

### 5.1 实现补充

以下是 spec 未定义、但实现中已落地的决策，评测时应一并纳入：

1. **`icon` 前置插槽**：模板在 `default` slot 之前渲染 `<slot name="icon">`，用于在标签文字左侧放图标。spec 的 Slots 表只列了 `default`，属实现补充，未回改 spec。已同步标注在 3.3 与第 9 节。
2. **`close` 载荷可选**：`TagEmits` 声明为 `close: [event?: MouseEvent]`，且**不继承** `BaseEmits`。原因是 `BaseEmits` 已定义 `close: []`，若继承再改签名会触发 TS 接口扩展冲突；独立声明并把参数设为可选，兼容 `emit('close')` 与 `emit('close', event)` 两种调用。spec 第 3.2 节写的是必填 `MouseEvent`。
3. **`color` 不设默认值**：`withDefaults` 中省略 `color`，让其为 `undefined`，与 spec 的"默认 -"对齐。`''` 与 `undefined` 在 `!props.color` 下判定一致，不影响 B-07 与 E-01 的判定结果。
4. **`disabled` 走 JS 层拦截**：`handleClose` 中 `if (props.disabled || !props.closable) return`，不依赖按钮原生 `disabled` 属性。原因见 7.1。
5. **修饰 class 采用"非默认才加"**：`type` / `effect` / `size` 三个维度都先与默认值比较，非默认才追加修饰 class，与 spec B-02 / B-03 / B-05 的"非默认时"措辞严格一致。

### 5.2 避免过度工程

以下场景本阶段明确**不处理**，不需要补测试：

- 不做 `color` 与 `effect` 的配色联动推导（两者是独立维度，`color` 只管背景色，`effect` 只管风格 class）
- 不做 `closable` 关闭后的自动隐藏/移除动画（这是使用方在 `close` 事件里自行决定的事）
- 不做 `size` 为非法字符串时的兜底校验（类型层已用 `SizeState` union 约束）

---

## 6. 可访问性

- **A-01** 根元素 `role="status"`，让屏幕阅读器能播报标签内容 —— **spec 测试表未覆盖**（无对应 T 编号），已通过人工核对实现确认属性存在
- **A-02** 关闭按钮为 `<button type="button">`，有 `aria-label="关闭"` —— 对应 T-14，jsdom 可验证
- **A-03** `disabled=true` 时，关闭按钮设置 `aria-disabled="true"` 且 `tabindex="-1"` —— 对应 T-15，jsdom 可验证

三条均可静态断言，无需真机浏览器验证；标签的真实播报时机（`role="status"` 的 live region 行为）属于屏幕阅读器运行时表现，本阶段不做验证。

---

## 7. 测试用例清单

当前 **15/15 全绿**（`pnpm test -- src/components/tag/Tag.test.ts`）。

| 编号 | 关联行为 | Given | When | Then | 优先级 | 状态 |
|---|---|---|---|---|---|---|
| T-01 | B-01 | mount，slot 文本 `'标签'` | 取根元素 | tagName `SPAN`，class 含 `vc-tag`，文本含 `'标签'` | P0 | 全绿 |
| T-02 | B-02 | `{ type: 'success' }` | 取 class | 含 `vc-tag--success` | P0 | 全绿 |
| T-03 | B-03 | `{ effect: 'plain' }` | 取 class | 含 `vc-tag--plain` | P0 | 全绿 |
| T-04 | B-04 | `{ round: true }` | 取 class | 含 `vc-tag--round` | P1 | 全绿 |
| T-05 | B-05 | `{ size: 'small' }` | 取 class | 含 `vc-tag--small` | P0 | 全绿 |
| T-06 | B-06 | `{ disabled: true }` | 取 class | 含 `vc-tag--disabled` | P1 | 全绿 |
| T-07 | B-07 | `{ color: '#f00' }` | 取 style/class | style 含 `background-color`，不含 `vc-tag--info` | P1 | 全绿 |
| T-08 | B-08 | `{ closable: true }` | 查找关闭按钮 | 存在 `vc-tag__close` | P0 | 全绿 |
| T-09 | B-09 | `{ closable: false }` | 查找关闭按钮 | 不存在 | P0 | 全绿 |
| T-10 | B-10 | `{ closable: true }`，点击关闭按钮 | 取 emitted | 有 `close` 事件 | P0 | 全绿 |
| T-11 | B-11 | `{ closable: true, disabled: true }`，点击关闭按钮 | 取 emitted | 无 `close` 事件 | P1 | 全绿 |
| T-12 | B-12 | slot 文本 `'内容'` | 取根元素文本 | 含 `'内容'` | P0 | 全绿 |
| T-13 | E-01 | `{ type: 'success', color: '#f00' }` | 取 class | 不含 `vc-tag--success` | P2 | 全绿 |
| T-14 | A-02 | `{ closable: true }` | 取关闭按钮 | tagName `BUTTON`，aria-label 为 `'关闭'` | P1 | 全绿 |
| T-15 | A-03 | `{ closable: true, disabled: true }` | 取关闭按钮 aria | aria-disabled 为 `'true'`，tabindex 为 `'-1'` | P2 | 全绿 |

用例数与 [Tag.test.ts](./Tag.test.ts) 中的 `it` 数量一致（15 条），逐条可对应。spec 的 A-01 无对应 T 编号，已在第 6 节注明原因。

### 7.1 测试注意点

本轮红→绿过程中沉淀的写法坑：

1. **`trigger('click')` 会绕过原生 `disabled`**：jsdom 里对 `<button disabled>` 触发 click 仍会调用处理函数，所以 B-11 只能靠 `handleClose` 里的 JS 层 `return` 拦截。若把拦截逻辑只写在按钮 `disabled` 属性上，T-11 会红。
2. **style 断言只断 `background-color` 的存在，不断色值**：Vue 会把 `#f00` 归一化成 `rgb(255, 0, 0)` 写进 style，直接断言 `'#f00'` 会失败。
3. **T-07 与 T-13 必须成对**：只断言"color 生效"，会放过"type 色 class 与自定义背景色同时渲染"的 bug；必须补一条"不含 type 色 class"的反向断言。
4. **T-08 与 T-09 也必须成对**：只测 `closable=true` 有按钮，会放过 `v-if` 恒真的 bug。
5. **根元素静态 class 与 `tagClasses` 不重复**：`vc-tag` 由模板静态 `class` 提供，`tagClasses` 数组里不再出现，避免按钮 class 串台到根元素（见 8.3 第 1 条）。

---

## 8. 实现提示

### 8.1 骨架

```html
<span class="vc-tag" :class="tagClasses" :style="tagStyle" role="status">
    <slot name="icon"></slot>
    <slot></slot>
    <button
        v-if="closable"
        type="button"
        :class="{ 'vc-tag__close': closable }"
        aria-label="关闭"
        :aria-disabled="disabled"
        :tabindex="disabled ? -1 : 0"
        @click="handleClose"
    ></button>
</span>
```

`tagClasses` 聚合五个维度（type / effect / size / round / disabled），`tagStyle` 只在 `color` 有值时返回 `{ backgroundColor }`。

### 8.2 关键提示

- 前三个维度（type / effect / size）用"与默认值比较"的三元表达式产出字符串，后两个（round / disabled）用对象语法，Vue 的 class 归一化会忽略 `null` 与 `false`。
- `color` 的判定同时作用于两处：`tagStyle` 决定是否写 `backgroundColor`，`tagClasses` 决定是否跳过 type 色 class。两处必须用同一个 `!props.color` 条件，否则 E-01 会破。
- 关闭按钮的内容当前为空，视觉叉号需由样式层（`vc-tag__close`）承担；`aria-label` 已保证可访问名不缺失。
- `handleClose` 同时判断 `disabled` 与 `closable`：`disabled` 拦业务，`closable` 兜住"按钮被 v-if 判定为真但状态已翻转"的边界。

### 8.3 不要做的事

1. **不要把 `vc-tag__close` 放进 `tagClasses`**：那样 class 会挂到根元素，`find('.vc-tag__close')` 命中的是根 span，导致点击无事件、`tagName` 断言失败（本轮 T-10 / T-14 / T-15 的红就是这个根因）。
2. **不要用模板字符串拼布尔修饰符**：`vc-tag--${props.round}` 会产出 `vc-tag--true`，必须用对象语法 `{ 'vc-tag--round': props.round }`。
3. **不要用 `color` 作为 style 属性名**：`color` 是文字色，B-07 要的是背景色，必须写 `backgroundColor`。
4. **不要只靠原生 `disabled` 属性拦截点击**：见 7.1 第 1 条，jsdom 与部分浏览器对 disabled 按钮的 click 派发行为不一致，必须在 JS 层显式 `return`。
5. **不要在 type 色 class 上省略 `!props.color` 判定**：否则自定义背景色与类型色 class 会同时渲染，E-01 直接破。

---

## 9. 完成自查

- [x] 根元素为 `<span>` 且 class 含 `vc-tag`（B-01）
- [x] type / effect / size 三个维度均为"非默认才加修饰 class"（B-02 / B-03 / B-05）
- [x] `round` / `disabled` 用对象语法产出 `vc-tag--round` / `vc-tag--disabled`（B-04 / B-06）
- [x] `color` 有值时写 `backgroundColor` 且跳过 type 色 class（B-07 / E-01）
- [x] 关闭按钮受 `closable` 控制渲染，class 为 `vc-tag__close` 且挂在按钮自身（B-08 / B-09）
- [x] 点击关闭按钮触发 `close`，`disabled` 时不触发（B-10 / B-11 / E-02）
- [x] 根元素 `role="status"`、关闭按钮 `aria-label="关闭"`、禁用时 `aria-disabled` 与 `tabindex=-1`（A-01 / A-02 / A-03）
- [x] 15 条 T 用例全部通过，无跳过
- [x] 全量测试无回归、`pnpm type-check` 无错误
- [x] 超出 spec 的实现已注明：`icon` slot（3.3 / 5.1 / 本清单）、`close` 载荷可选（3.2 / 5.1）
- [x] 未擅自回改 spec 文件，偏差仅在本文档记录

---

## 10. 变更记录

### 0.0.0 空框架

仅建立组件骨架：`<script setup lang="ts">` + `defineOptions({ name: 'VcTag' })` + `withDefaults(defineProps<TagProps>())` + 根 `<span>`。

### 0.1.0 首版（本轮红→绿修复）

| 决策 | 原因 |
|---|---|
| `backgroundColor` 替代 `color` 作为 style 属性名 | B-07 要的是背景色，`color` 是文字色，原写法让 T-07 红 |
| 对象语法 `{ 'vc-tag--round': props.round }` 替代模板字符串 `` `vc-tag--${props.round}` `` | 布尔值会被拼成 `vc-tag--true`，T-04 红 |
| `vc-tag--disabled` 替代 `vc-tag-disabled` | BEM 修饰符要求双连字符，与 spec B-06 对齐，T-06 红 |
| `vc-tag__close` 从 `tagClasses` 移到按钮自身 | class 挂在根元素会让 `find('.vc-tag__close')` 命中根 span，导致 T-10 / T-14 / T-15 红 |
| type 色 class 增加 `!props.color` 前置判定 | E-01 要求自定义色优先，原写法两个 class 同时渲染，T-13 红 |
| 修饰 class 改为"非默认才加" | 与 spec B-02 / B-03 / B-05 的"非默认时"措辞对齐 |
| `close` 载荷声明为可选 `event?: MouseEvent`，`TagEmits` 不继承 `BaseEmits` | 继承会与 `BaseEmits.close: []` 的签名冲突；可选参数兼容两种 `emit` 调用 |
