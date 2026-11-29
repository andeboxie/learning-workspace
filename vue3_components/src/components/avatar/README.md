# VcAvatar 组件归档

## 1. 元数据

| 字段 | 值 |
|---|---|
| 组件名 | `VcAvatar` |
| 分类 | 数据展示 |
| 所属阶段 | Stage-3 |
| 组件文件 | [./Avatar.vue](./Avatar.vue) |
| Props 定义 | [./AvatarProps.ts](./AvatarProps.ts) |
| Emits 定义 | [../../emits/AvatarEmits.ts](../../emits/AvatarEmits.ts) |
| 测试文件 | [./Avatar.test.ts](./Avatar.test.ts) |
| 规格文档 | [../../../docs/stage-3-display/Avatar.spec.md](../../../docs/stage-3-display/Avatar.spec.md) |
| 依赖组件 | `Icon`（`VcIcon`）—— spec 元数据记为"无"，属实现补充，见 5.1 |
| 测试状态 | 22/22 全绿 |

---

## 2. 设计意图

展示用户头像或品牌图标，支持图片、文字兜底、图标三种模式。图片加载失败时自动降级到文字或图标。

**不解决**：头像组（AvatarGroup，后续迭代）、在线状态点（留给 Badge 组合）、头像上传。

**与 Icon 组件的核心差异**：`Icon` 是通用图标渲染单元，`name` / `size` / `color` / `spin` 全部可独立控制；`Avatar` 是头像容器，尺寸与形状由自身决定，图标模式只是它的一种兜底形态，内部复用 `VcIcon` 渲染且尺寸跟随头像的样式层。两者是"容器与零件"的关系，Avatar 依赖 Icon 而非并列。

---

## 3. API 规格

### 3.1 Props

| 名称 | 类型 | 默认值 | 必填 | 行为说明 |
|---|---|---|---|---|
| `src` | `string` | - | 否 | 图片地址 |
| `size` | `number \| 'small' \| 'medium' \| 'large'` | `'medium'` | 否 | 尺寸（数字为像素值） |
| `shape` | `'circle' \| 'square'` | `'circle'` | 否 | 形状 |
| `icon` | `string` | - | 否 | 图标名称（对应 `src/assets/icons/{name}.svg`） |
| `alt` | `string` | - | 否 | 图片替代文本 |

实现中 `size` 的类型为 `number | SizeState`（见 5.1 第 1 条），`shape` 为 `ShapeState` union；`withDefaults` 只声明了 `size` 与 `shape` 两个默认值，其余保持 `undefined`。

### 3.2 Emits

| 事件名 | 载荷类型 | 触发时机 |
|---|---|---|
| `error` | `Event` | 图片加载失败时 |

`AvatarEmits` 不继承 `BaseEmits`，独立声明 `error: [event: Event]`，与 spec 一致；`handleError` 直接透传原始事件对象。不继承 `BaseEmits` 的原因见 5.1 第 2 条。

### 3.3 Slots

| 名称 | 说明 |
|---|---|
| `default` | 兜底内容（覆盖文字/图标，优先级最高） |
| `icon` | 自定义图标（覆盖 `icon` prop） |

### 3.4 Expose

无。

---

## 4. 行为约束

### 渲染与 DOM

- **B-01** 根元素为 `<span>`，class 含 `vc-avatar`
- **B-02** `shape='circle'` 时，class 含 `vc-avatar--circle`
- **B-03** `shape='square'` 时，class 含 `vc-avatar--square`
- **B-04** `size='small'` / `'large'` 时，class 含 `vc-avatar--small` / `vc-avatar--large`
- **B-05** `size` 为数字时，根元素 `style.width` 与 `style.height` 为该数值的像素值

### 图片模式

- **B-06** `src` 有值且加载成功时，渲染 `<img>` 元素，`src` 属性为传入值
- **B-07** `alt` prop 透传给 `<img>` 的 `alt` 属性
- **B-08** `src` 加载失败时，触发 `error` 事件，且不再渲染 `<img>`（降级到文字/图标）

### 兜底模式

- **B-09** `src` 无值时，渲染兜底内容：优先 default slot，其次 icon prop/slot，最后无内容
- **B-10** 图片加载失败后，降级到兜底内容（与 B-09 相同的优先级）
- **B-11** `icon` prop 有值且无 default slot 时，渲染图标（class `vc-avatar__icon`）
- **B-12** 提供 `icon` slot 时，覆盖 `icon` prop 的图标渲染

### 尺寸数字

- **B-13** `size` 为数字时，根元素的 `style.width` 与 `style.height` 均为 `${size}px`

---

## 5. 边界条件与异常

- **E-01** `src` 与 `icon` 同时传入：优先渲染图片，图片失败后降级到 icon
- **E-02** `src` 为空字符串：视为无图片，直接进入兜底模式
- **E-03** `size` 为 0 或负数：忽略数字尺寸，使用默认 `medium` 档位
- **E-04** 所有内容源都无值（无 src、无 icon、无 default slot）：渲染一个空的 Avatar 框，不报错
- **E-05** default slot 与 icon 同时存在：default slot 优先

### 5.1 实现补充

以下是 spec 未定义或与 spec 有出入、但实现中已落地的决策：

1. **`size` 类型放开为 `number | SizeState`**：spec 的 Props 表写的是 `number \| 'small' \| 'medium' \| 'large'`，初版 `AvatarProps.size` 只有 `SizeState`（字符串联合），导致数字尺寸用例触发 TS2322。改为 `size?: number | SizeState` 后与 spec 对齐。`SizeState` 是 `'medium' | 'small' | 'large'` 的 union，数字档与字符串档在实现中分流处理（见第 3 条）。
2. **`error` 载荷为原始 `Event`，`AvatarEmits` 不继承 `BaseEmits`**：`BaseEmits` 已定义 `error: [message: string]`，若继承后再把签名改成 `Event` 会触发 TS 接口扩展冲突（与 Tag 组件当初处理 `close` 载荷的思路一致）。因此 `AvatarEmits` 独立声明 `error: [event: Event]`，`handleError` 直接 `emit('error', event)` 透传原始事件。初版曾复用公共 `getValue(event)` 取值，但 `getValue` 读的是 `event.target.value`，`<img>` 错误事件的 target 是 `HTMLImageElement`（无 `value` 属性），载荷会恒为空字符串；已改为透传原始事件，并移除了对 `getValue` 的引用。
3. **`imgError` 用 `ref<boolean>` 而非 `computed`**：初版写成 `let onError = ''` + `imgError = computed(() => onError !== undefined)`，`'' !== undefined` 恒为 `true`，导致 `<img>` 永不渲染。改用 `const imgError = ref(false)`，在 `handleError` 中 `imgError.value = true`。必须用 `ref`：`computed` 包住非响应式 `let` 不会随其变化重算。
4. **`hasImage` 复用公共 `isNotEmpty`**：`hasImage = isNotEmpty(props.src)`，`isNotEmpty`（`src/utils/function.ts`）语义为 `!== undefined && !== null && !== ''`，正好覆盖 E-02 的"空字符串视为无图片"。初版只判 `!== undefined`，空串会误渲染。
5. **数字尺寸档的 class 与 style 分流**：`avatarStyle` 仅在 `typeof size === 'number' && size > 0` 时产出 `{ width, height }`，否则返回 `{}`；`avatarClass` 在数字档时不拼 `vc-avatar--{size}`（数字尺寸交给 style），数字档 `<= 0` 时回退拼 `vc-avatar--medium`（E-03），字符串档照常拼档位 class。避免产出 `vc-avatar--48`、`vc-avatar--0` 这类幽灵 class，以及 `mediumpx` 这类无效 style。
6. **图标模式接入 `VcIcon` 组件**：spec 元数据"依赖组件"记为"无"，但 B-11 要求渲染图标。实现 `import VcIcon from '@/components/icon/Icon.vue'`，并把 `<VcIcon v-if="icon" :name="icon!">` 放在 **具名 slot `icon` 的默认内容位置**，从而天然实现 B-12 的"slot 覆盖 prop"。spec 重构方向第 1 条也建议"与阶段 1 的 Icon 组件对齐"，此处即为落地。已登记在 1、3.3（无）、第 9 节。
7. **`defineOptions` name 为 `VcAvatar`**：与 spec 元数据一致，也与 Tag / Badge / Icon 的 `Vc` 前缀统一（初版为 `Avatar`）。
8. **A-03 的可读文本只取自 `alt`**：spec 的 A-03 写"若有可读内容"，但 default slot 的内容无法在运行时可靠提取（可能是任意 HTML），因此实现把"可读内容"解释为"`alt` prop 提供了文本"。兜底态（无图或图错）且 `alt` 非空时，通过 `rootA11yAttrs` 计算属性让根元素输出 `role="img"` 与 `aria-label`；其余情况返回空对象，`v-bind` 会自动跳过，避免出现无名的 `role="img"`。

### 5.2 避免过度工程

以下场景本阶段明确**不处理**，不需要补测试：

- 不做 AvatarGroup（spec 已明确"不解决"，后续迭代再引入 provide/inject 传默认尺寸与形状）
- 不做在线状态点（留给 Badge 组合）
- 不做头像上传
- 不精确计算图标的像素尺寸（`VcIcon` 默认 `size='1em'`，随父级 `font-size` 缩放即可；如后续需要精细控制，交给 `.vc-avatar__icon` 的样式层）
- 不做 `src` 加载中的骨架/过渡态（spec 未定义）

---

## 6. 可访问性

- **A-01** 图片模式 `<img>` 的 `alt` 有值时作为可访问名 —— 对应 T-07，jsdom 可验证
- **A-02** `alt` 无值时 `<img>` 的 `alt` 为空字符串（装饰性图片）—— 对应 T-18，jsdom 可验证。模板用 `:alt="alt ?? ''"` 保证始终输出 `alt` 属性，不会缺省成 `undefined`
- **A-03** 兜底模式且 `alt` 提供可读文本时，根元素输出 `role="img"` 与 `aria-label="alt"` —— 对应 T-20（正例）/ T-21（反例），jsdom 可验证。可读文本只取自 `alt` prop：不尝试从 default slot 静态提取文本（slot 内容可能是任意 HTML，提取不可靠），也不在无文本时裸加 `role="img"`（那会把可见文字屏蔽成"无名图片"，比不加更差）
- **A-04** 图标模式无文字时，图标需有 `aria-label` 或被屏幕阅读器忽略 —— 实现中 `VcIcon` 未传 `ariaLabel`，其 `iconAttrs` 会自动挂 `aria-hidden="true"`，命中"被忽略"分支。已补 T-22 自动化断言 `aria-hidden="true"`。

a11y 的静态断言（`alt` / `role` / `aria-label` / `aria-hidden` 属性）均可在 jsdom 验证；屏幕阅读器的实际播报表现需真机 + 读屏软件验证，本阶段不做。

---

## 7. 测试用例清单

当前 **22/22 全绿**（`pnpm test -- src/components/avatar/Avatar.test.ts`）。

| 编号 | 关联行为 | Given | When | Then | 优先级 | 状态 |
|---|---|---|---|---|---|---|
| T-01 | B-01 | mount | 取根元素 | tagName `SPAN`，class 含 `vc-avatar` | P0 | 全绿 |
| T-02 | B-02 | mount（默认 shape） | 取 class | 含 `vc-avatar--circle` | P0 | 全绿 |
| T-03 | B-03 | `{ shape: 'square' }` | 取 class | 含 `vc-avatar--square` | P0 | 全绿 |
| T-04 | B-04 | `{ size: 'small' }` | 取 class | 含 `vc-avatar--small` | P0 | 全绿 |
| T-05 | B-05 | `{ size: 48 }` | 取 style | width 与 height 均为 `'48px'` | P0 | 全绿 |
| T-06 | B-06 | `{ src: 'a.jpg' }` | 查找 img | 存在 `<img>`，src 为 `'a.jpg'` | P0 | 全绿 |
| T-07 | B-07 | `{ src: 'a.jpg', alt: '头像' }` | 取 img alt | 为 `'头像'` | P1 | 全绿 |
| T-08 | B-08 | `{ src: 'bad.jpg' }`，触发 img error | 取 emitted/查找 img | 有 `error` 事件（载荷为原始 `Event`），img 不再渲染 | P0 | 全绿 |
| T-09 | B-09 | 无 src 无 icon | 查找 img | 不存在 | P0 | 全绿 |
| T-10 | B-10 | `{ src: 'bad.jpg' }`，触发 error 后 | 查找 img | 不存在 | P1 | 全绿 |
| T-11 | B-11 | `{ icon: 'check' }` | 查找图标 | 存在 `vc-avatar__icon` | P1 | 全绿 |
| T-12 | B-12 | slots `{ icon: '<i>custom</i>' }` | 取图标内容 | 含 `'custom'` | P2 | 全绿 |
| T-13 | B-13 | `{ size: 32 }` | 取 style | width 为 `'32px'`，height 为 `'32px'` | P0 | 全绿 |
| T-14 | E-02 | `{ src: '' }` | 查找 img | 不存在 | P1 | 全绿 |
| T-15 | E-03 | `{ size: 0 }` | 取 class | 含 `vc-avatar--medium`，无数字尺寸 style | P2 | 全绿 |
| T-16 | E-04 | 无任何内容源 | 取根元素 | 存在空 Avatar 框，不报错 | P1 | 全绿 |
| T-17 | E-05 | slots `{ default: '张' }`，`{ icon: 'check' }` | 取内容 | 含 `'张'`，不含图标 | P2 | 全绿 |
| T-18 | A-02 | `{ src: 'a.jpg' }` 无 alt | 取 img alt | 为 `''` | P1 | 全绿 |
| T-19 | B-11 | `{ icon: 'check' }` | 查找 `vc-avatar__icon` 内部 | 存在 `vc-icon`，且内部有 `svg` | P1 | 全绿 |
| T-20 | A-03 | `{ alt: '头像' }`（无 src） | 取根元素属性 | 有 `role="img"` 且 `aria-label="头像"` | P1 | 全绿 |
| T-21 | A-03 | `{ src: 'a.jpg', alt: '头像' }` | 取根元素属性 | 无 `role` 与 `aria-label` | P1 | 全绿 |
| T-22 | A-04 | `{ icon: 'check' }`（图标模式无文字） | 取 vc-icon 属性 | `aria-hidden="true"` | P1 | 全绿 |

用例数与 [Avatar.test.ts](./Avatar.test.ts) 中的 `it` 数量一致（22 条），逐条可对应。T-19 覆盖 B-11 中"渲染图标"的真实缺口（原 T-11 只断言容器存在，不验证图标本体）；T-20 / T-21 覆盖 A-03（兜底有 `alt` 时输出 `role="img"` 与 `aria-label`，图片模式不输出）；T-22 覆盖 A-04（图标模式 `VcIcon` 自动挂 `aria-hidden`）。a11y 全部编号均有对应 T 编号。

### 7.1 测试注意点

本轮红→绿过程中沉淀的写法坑：

1. **`imgError` 必须可响应**：用 `computed` 包一个普通 `let`（`imgError = computed(() => onError !== undefined)`）不会随 `onError` 变化重算，且 `'' !== undefined` 恒真。这类错误会让整个图片模式静默失效，且表现为"6 条红测同一根因"。
2. **jsdom 里对不存在的节点 `trigger` 会抛错**：`wrapper.find('img').trigger('error')` 在 img 不存在时抛 `Cannot call trigger on an empty DOMWrapper`。T-08 / T-10 之所以红，是"级联受害"——根因是 img 从未渲染，不是 error 事件本身没处理。
3. **要警惕"假绿"**：修复前 T-09 / T-14 之所以通过，不是因为 `hasImage` 判定正确，而是因为 img 永不被渲染。修好 `imgError` 后，若不同时把 `hasImage` 的空串判定补上，T-14 会立刻转红。断言"不存在"的用例很容易被上游 bug 掩盖成假绿。
4. **`size` 为数字时不要只断 style、也不要放过 class**：数字档要求"有 style 宽高、无幽灵 class"；字符串档要求"有档位 class、无 px style"。两类断言方向相反，需分别覆盖（T-05 / T-13 断 style，T-04 断 class，T-15 断"回退 medium + 无数字 style"）。
5. **T-19 依赖真实图标资源**：它断言 `icon: 'check'` 能渲染出 `svg`，依赖 `src/assets/icons/check.svg` 存在。若该资源被删除或改名，T-19 会红——这属于预期行为（真实素材依赖），不是脆弱测试。
6. **接入子组件后原有用例仍有效**：T-11 只断容器、T-12 只断 slot 内容，两者都不关心容器内部是否渲染了 SVG，因此接入 `VcIcon` 后依旧全绿；真正验证"图标本体渲染"的职责落在新增的 T-19。
7. **`error` 载荷用 `toBeInstanceOf(Event)` 锁类型**：T-08 除断言事件被触发外，还断言载荷是原始 `Event` 对象，防止实现回归到"复用文本工具取值"——那样载荷会退化成空字符串，事件虽在但无信息量。
8. **用例引用的图标名要与真实资源一致**：T-11 / T-17 的 `icon` 值已对齐到真实存在的 `check`（`src/assets/icons/` 下唯一图标）。只断容器的用例即使名字无资源也能通过，容易掩盖问题，因此值与资源保持一致更稳妥。
9. **条件性输出的 a11y 属性要成对写正反例**：A-03 若只写 T-20（有 `alt` 时有 `role`），就漏掉了"无条件给根元素加 `role="img"`"这一错误实现；T-21（图片模式无 `role`）正是锁住反例边界。凡是"条件性输出属性"的行为，都应同时覆盖"条件成立"与"条件不成立"两侧。
10. **子组件的 a11y 契约要在父组件里验证**：T-22 直接找 `.vc-avatar__icon .vc-icon` 断 `aria-hidden="true"`，是在 Avatar 组件层面锁住"图标模式下装饰性图标会被忽略"这一 a11y 承诺。虽然 `VcIcon` 自身可能有对应测试，但 Avatar 作为容器也有义务断言最终 DOM 输出符合 A-04。

---

## 8. 实现提示

### 8.1 骨架

```html
<span class="vc-avatar" :class="avatarClass" :style="avatarStyle">
    <img
        v-if="hasImage && !imgError"
        :src="src"
        :alt="alt ?? ''"
        class="vc-avatar__img"
        @error="handleError"
    />
    <span v-else-if="$slots.default" class="vc-avatar__text">
        <slot></slot>
    </span>
    <span v-else-if="icon || $slots.icon" class="vc-avatar__icon">
        <slot name="icon">
            <VcIcon v-if="icon" :name="icon!"></VcIcon>
        </slot>
    </span>
</span>
```

分支优先级即 spec 的 B-09 / B-10：`img`（有图且未出错）> `default` slot > `icon`（prop 或 slot）。

### 8.2 关键提示

- `hasImage` 用公共 `isNotEmpty(props.src)`，一步覆盖 `undefined` / `null` / `''` 三种空值，对应 E-02。
- `imgError` 是 `ref<boolean>(false)`，`handleError` 里先 `imgError.value = true` 再 `emit('error', getValue(event))`；顺序上先置位保证同一 tick 内 `v-if` 就切到兜底分支。
- `avatarClass` 与 `avatarStyle` 必须用同一套"数字档"判定（`typeof size === 'number' && size > 0`），否则会出现"class 认为是数字、style 认为是档位"的不一致。
- `size` 为数字 `<= 0` 时回退 `vc-avatar--medium`，是把 E-03 的兜底落在 class 上；此时 `avatarStyle` 返回 `{}`，不写 px。
- 图标渲染放在具名 slot 的默认内容里是接入 `VcIcon` 的关键：外部传 `icon` slot 时会替换掉默认内容，B-12 无需额外判断。
- `:alt="alt ?? ''"` 保证 `<img>` 始终带 `alt` 属性（A-02），而不是缺省不输出。

### 8.3 不要做的事

1. **不要用 `computed` 包一个普通 `let` 当状态**：非响应式变量变了 `computed` 不会重算，图片模式会整体失效（本轮 T-06 / T-07 / T-08 / T-10 / T-18 同一根因）。
2. **不要让 `hasImage` 只判 `!== undefined`**：空字符串 `src` 会被当成有图，E-02 / T-14 破；必须排除 `''`（用 `isNotEmpty` 最省事）。
3. **不要给字符串档 `size` 写 `px` style**：`size='medium'` 会产出 `width: 'mediumpx'` 的无效声明；数字档之外应返回 `{}`。
4. **不要在数字档拼 `vc-avatar--{size}`**：会产出 `vc-avatar--48` / `vc-avatar--0` 这类幽灵 class；数字尺寸交给 style，`<= 0` 时改拼 `vc-avatar--medium`。
5. **不要把 `VcIcon` 放到具名 slot 之外**：放在 `<slot name="icon">` 内部才会被外部 slot 覆盖；放到外面会导致 B-12 / T-12 破。
6. **不要在 jsdom 里对可能不存在的节点直接 `trigger`**：先确认节点存在，否则会抛 `Cannot call trigger on an empty DOMWrapper`，让红测的报错信息偏离真实根因。
7. **不要靠 `src` 与 `icon` 的先后顺序区分优先级**：优先级由模板的 `v-if / v-else-if` 链决定（img > default > icon），不是写在 props 上的顺序（E-01）。

---

## 9. 完成自查

- [x] 根元素为 `<span>` 且 class 含 `vc-avatar`（B-01）
- [x] `shape` 默认 `circle`、`square` 时 class 分别为 `vc-avatar--circle` / `vc-avatar--square`（B-02 / B-03）
- [x] 字符串档 `size` 产出 `vc-avatar--{size}` class（B-04）
- [x] 数字档 `size > 0` 时 style 宽高为 `${size}px`，且不拼幽灵 size class（B-05 / B-13）
- [x] `src` 有值时渲染 `<img>` 且 `src` 属性为传入值（B-06）
- [x] `alt` 透传给 `<img>`，无值时输出空字符串（B-07 / A-02）
- [x] img 加载失败时 emit `error` 且不再渲染 `<img>`，降级到兜底（B-08 / B-10 / E-01）
- [x] `src` 空值（含 `''`）时直接进入兜底模式，不渲染 img（B-09 / E-02）
- [x] 兜底优先级：default slot > icon slot / icon prop（B-09 / B-11 / B-12 / E-05）
- [x] 图标模式接入 `VcIcon`，容器内渲染出 `vc-icon` 与 `svg`（B-11 / T-19）
- [x] 兜底模式且有 `alt` 时根元素输出 `role="img"` 与 `aria-label`；图片模式不输出（A-03 / T-20 / T-21）
- [x] 图标模式下 `VcIcon` 自动挂 `aria-hidden="true"`（A-04 / T-22）
- [x] `size` 为 0 或负数时回退 `medium` 档且不写数字尺寸 style（E-03）
- [x] 无任何内容源时渲染空框且不报错（E-04）
- [x] 22 条 T 用例全部通过，无跳过
- [x] 全量测试无回归、`pnpm type-check` 无错误
- [x] 依赖与偏差已注明：依赖 `VcIcon`（第 1 / 5.1 / 本节）；`error` 载荷与 spec 的 `Event` 对齐（3.2 / 5.1 / 7.1）；A-03 已实现并补测（第 6 / 7 节）
- [x] T-19 / T-20 / T-21 / T-22 已同步回 spec 测试表（续号），A-03 / A-04 措辞亦同步为实际规则；其余偏差仅在本文档记录，未擅自改动 spec 的 API/行为条款

---

## 10. 变更记录

### 0.0.0 空框架

仅建立组件骨架：`<script setup lang="ts">` + `defineOptions` + `withDefaults(defineProps<AvatarProps>())` + 根 `<span>` 与三个 `v-if / v-else-if` 分支。

### 0.1.0 首版（本轮红→绿修复 + Icon 接入）

| 决策 | 原因 |
|---|---|
| `imgError` 由 `computed` 改为 `ref<boolean>(false)` | `computed` 包非响应式 `let`（`onError = ''`）不会重算，且 `'' !== undefined` 恒真，`<img>` 永不渲染（T-06 / T-07 / T-08 / T-10 / T-18 同一根因） |
| `hasImage` 改为 `isNotEmpty(props.src)` 替代 `props.src !== undefined` | 排除空字符串，满足 E-02 / T-14；否则修好 `imgError` 后 T-14 会转红 |
| `handleError` 内先 `imgError.value = true` 再 `emit` | 置位与事件同 tick，保证 `v-if` 立即切到兜底分支 |
| `avatarStyle` 加 `typeof size === 'number' && size > 0` 守卫 | 原写法对字符串档产出无效的 `mediumpx`，数字档之外应返回 `{}` |
| `avatarClass` 数字档不拼 size 段、`<= 0` 回退 `vc-avatar--medium` | 避免 `vc-avatar--48` / `vc-avatar--0` 幽灵 class，满足 E-03 / T-15 |
| `AvatarProps.size` 放开为 `number \| SizeState` | spec 要求数字尺寸，原类型只允许字符串联合，3 处 TS2322 |
| 接入 `VcIcon` 渲染图标模式 | B-11 要求渲染图标；spec 重构方向亦建议与阶段 1 Icon 对齐。放在具名 slot 默认内容位置，一并满足 B-12 的 slot 覆盖 |
| `defineOptions` name 由 `Avatar` 改为 `VcAvatar` | 与 spec 元数据及 Tag / Badge / Icon 的 `Vc` 前缀统一 |
| 补 T-19 并同步回 spec 测试表 | 原 T-11 只断容器存在，不验证图标本体，存在"容器建了没渲染"的取巧空间；用真实资源 `check.svg` 验证 `vc-icon` 与 `svg` |

### 0.2.0 债务修复

| 决策 | 原因 |
|---|---|
| `AvatarEmits` 不再继承 `BaseEmits`，独立声明 `error: [event: Event]` | `BaseEmits` 的 `error: [message: string]` 与 spec 的 `Event` 冲突，继承后改签名会触发 TS 接口扩展错误（与 Tag 处理 `close` 的思路一致） |
| `handleError` 由 `emit('error', getValue(event))` 改为 `emit('error', event)` | `getValue` 读 `event.target.value`，`<img>` 的错误事件 target（`HTMLImageElement`）没有 `value`，载荷恒为空字符串，事件失去信息量 |
| 移除 `Avatar.vue` 中对 `getValue` 的引用 | 载荷改为透传原始事件后不再使用；`tsconfig.app.json` 的 `noUnusedLocals` 会报错 |
| T-08 增加 `toBeInstanceOf(Event)` 断言 | 锁住载荷类型契约，防止回归到"复用文本工具取值"的空字符串形状 |
| T-11 / T-17 的 `icon` 值由 `'user'` 改为 `'check'`（测试与 spec 同步） | `src/assets/icons/` 仅有 `check.svg`，原值无对应资源；虽只断容器仍会误导，值与真实资源对齐 |

### 0.3.0 A-03 兜底模式 a11y

| 决策 | 原因 |
|---|---|
| 新增 `rootA11yAttrs` 计算属性，模板根 `span` 用 `v-bind` 绑定 | 兜底态且有 `alt` 时输出 `role="img"` + `aria-label`；返回空对象时 `v-bind` 自动跳过，避免出现无名的 `role="img"` 把可见文字屏蔽掉 |
| 可读文本只取自 `alt` prop，不从 default slot 提取 | slot 内容可能是任意 HTML，静态提取不可靠；`alt` 是唯一结构化的可读文本来源，语义与 A-01 / A-02 一致 |
| 补 T-20（正例）与 T-21（反例）并同步 spec 测试表 | 只写正例会漏掉"无条件加 `role="img"`"的错误实现；反例锁住"图片模式下 a11y 由 img 自身承担"的边界 |
| spec 的 A-03 措辞由"可加…（若有可读内容）"改为实际规则 | 归档要求 spec 与实现一致，原措辞无法指导实现与测试 |

### 0.4.0 A-04 图标 a11y

| 决策 | 原因 |
|---|---|
| 补 T-22 断言 `.vc-avatar__icon .vc-icon` 的 `aria-hidden="true"` | A-04 之前仅在 README 登记属"人工核对"，未自动化；`VcIcon` 未传 `ariaLabel` 时自动挂 `aria-hidden`，命中 spec 的"或被屏幕阅读器忽略"分支 |
| 在 Avatar 组件层面验证，而不只依赖 Icon 自身测试 | Avatar 作为容器有义务对最终 DOM 输出的 a11y 负责；子组件内部契约可能变，父组件层面的断言能兜住回归 |
