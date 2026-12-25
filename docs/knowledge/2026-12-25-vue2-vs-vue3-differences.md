# Vue2 vs Vue3 差异：对照表 + 各举一例

> 12-25 知识沉淀。扎根本项目真实代码：
> 本项目前端栈 = Vue 3.5 + Pinia 4 + Vue Router 5 + TypeScript + Vite 8，页面统一 `<script setup>` Composition API，状态用 Pinia。
> 验收：能闭卷复述对照表 + 两个举例（组件写法、状态管理），用本项目真实代码对比 Vue2 等价写法。

## 一、核心对照表

| 维度 | Vue2 | Vue3（本项目实际用法） |
|---|---|---|
| 响应式原理 | `Object.defineProperty` 劫持已有属性；新增属性、数组下标不响应，需 `$set` 补救 | `Proxy` 代理整个对象，新增/删除属性、数组变化天然响应，无需 `$set` |
| API 风格 | Options API：`data / methods / computed / watch / 生命周期` 按选项分块 | Composition API + `<script setup>`：相关逻辑内聚在一起，`ref / reactive / computed / watch` 按需 import |
| 状态管理 | Vuex：`state / mutations / actions / getters / modules`，改 state 必须走 mutations | Pinia：`defineStore`，`state / getters / actions`，**去掉 mutations 这层**，action 里直接改 state |
| 逻辑复用 | mixin：多个 mixin 同名冲突、数据来源不清、隐式依赖 | composable：`useXxx()` 函数，返回值显式解构，来源清晰无冲突 |
| 生命周期 | `beforeCreate / created / beforeMount / mounted / ...` | setup 本身替代 `beforeCreate + created`；其余加 `on` 前缀：`onMounted / onUnmounted ...` |
| 模板根节点 | 必须**单根**（多根报错） | Fragment 支持**多根**，模板可并列多个顶层元素 |
| v-model | 组件通信靠 `.sync` 修饰符（`v-bind:foo.sync`） | `v-model:foo` 直接绑定具名 prop，语义统一 |
| TypeScript | 支持弱（需要 `vue-property-decorator` 等装饰器补丁） | 一等公民（本项目全 TS，`vue-tsc --noEmit` 类型检查） |
| 构建工具 | webpack 为主（打包后启动） | Vite（本项目 vite 8，基于 ESM 按需编译，dev 秒启） |

## 二、举例 1：组件写法差异

用本项目真实文件 `src/pages/TaskSearch.vue`（12-24 新增的搜索页）。同一套「输入关键词 → 调接口 → 展示结果」逻辑，Vue3 用 `<script setup>`，Vue2 用 Options API。

### Vue3 写法（本项目真实代码，`TaskSearch.vue`）

```vue
<script setup lang="ts">
import { ref } from 'vue'
import { searchTasks, type TaskDoc } from '../api/taskSearch'

const keyword = ref('')
const results = ref<TaskDoc[]>([])
const loading = ref(false)
const searched = ref(false)

async function onSearch() {
  const kw = keyword.value.trim()
  if (!kw) return
  loading.value = true
  try {
    results.value = await searchTasks(kw)
    searched.value = true
  } finally {
    loading.value = false
  }
}
</script>

<template>
  <div>
    <input v-model="keyword" @keyup.enter="onSearch" />
    <button @click="onSearch" :disabled="loading">搜索</button>
    <p v-if="loading">搜索中...</p>
    <table v-else>
      <tr v-for="doc in results" :key="doc.id">
        <td>{{ doc.title }}</td>
      </tr>
    </table>
  </div>
</template>
```

特点：`keyword / results / loading / onSearch` 全部写在一块，**搜索相关逻辑内聚**；类型标注直接写在 `ref<TaskDoc[]>` 上。

### Vue2 等价写法（Options API）

```vue
<script lang="ts">
import { searchTasks, TaskDoc } from '../api/taskSearch'

export default {
  data() {
    return {
      keyword: '',
      results: [] as TaskDoc[],
      loading: false,
      searched: false,
    }
  },
  methods: {
    async onSearch() {
      const kw = this.keyword.trim()
      if (!kw) return
      this.loading = true
      try {
        this.results = await searchTasks(kw)
        this.searched = true
      } finally {
        this.loading = false
      }
    },
  },
}
</script>

<template>
  <!-- Vue2 必须单根，这里包一层 div -->
  <div>
    <input v-model="keyword" @keyup.enter="onSearch" />
    <button @click="onSearch" :disabled="loading">搜索</button>
    <p v-if="loading">搜索中...</p>
    <table v-else>
      <tr v-for="doc in results" :key="doc.id">
        <td>{{ doc.title }}</td>
      </tr>
    </table>
  </div>
</template>
```

### 对比要点（闭卷要能说出）

1. **逻辑组织**：Vue3 把「搜索这件事」的状态（keyword/results/loading）和行为（onSearch）写在相邻位置；Vue2 按选项拆到 `data` 和 `methods` 两处，逻辑被切开。组件大了以后 Vue3 的内聚优势明显。
2. **this**：Vue2 方法里到处是 `this.xxx`；Vue3 `<script setup>` 没有 `this`，直接用变量，且类型推导更准。
3. **根节点**：Vue3 模板可以多根（上面例子虽用了单根，但 `<template>` 下并列多个元素不会报错）；Vue2 必须用一个根 `<div>` 包起来。
4. **TS 体验**：Vue3 `ref<TaskDoc[]>([])` 直接有类型；Vue2 需要 `as TaskDoc[]` 断言，组件实例类型推断更绕。

## 三、举例 2：状态管理差异

用本项目真实文件 `src/stores/auth.ts`（登录态管理：token/userId 存内存 + localStorage 持久化，401 双层清空）。同一套登录态，Vue3 用 Pinia，Vue2 用 Vuex。

### Vue3 写法（本项目真实代码，`stores/auth.ts`）

```ts
import { defineStore } from 'pinia'
import { getSession, saveSession, clearSession, type AuthSession } from '../auth/token'

export const useAuthStore = defineStore('auth', {
  state: () => ({
    session: getSession(),
  }),
  getters: {
    isLoggedIn: (state) => state.session !== null,
    token: (state) => state.session?.token ?? null,
  },
  actions: {
    setSession(session: AuthSession) {
      this.session = session       // 直接改 state，无需 mutations
      saveSession(session)
    },
    clear() {
      this.session = null
      clearSession()
    },
  },
})
```

组件里用：`const auth = useAuthStore(); auth.setSession(...)`

### Vue2 等价写法（Vuex）

```ts
// store/auth.ts (Vuex)
const authModule = {
  state: {
    session: getSession(),
  },
  getters: {
    isLoggedIn: (state) => state.session !== null,
    token: (state) => state.session ? state.session.token : null,
  },
  mutations: {
    SET_SESSION(state, session) {   // 改 state 必须走 mutation
      state.session = session
    },
    CLEAR_SESSION(state) {
      state.session = null
    },
  },
  actions: {
    setSession({ commit }, session) {
      commit('SET_SESSION', session)
      saveSession(session)
    },
    clear({ commit }) {
      commit('CLEAR_SESSION')
      clearSession()
    },
  },
}
```

组件里用：`this.$store.dispatch('setSession', session)` / `this.$store.getters.token`

### 对比要点（闭卷要能说出）

1. **mutations 这层没了**：Vuex 规定「改 state 只能在 mutation」，action 要 `commit` 给 mutation；Pinia 直接在 action 里改 state（`this.session = session`），少一层样板代码，也没有字符串常量（`'SET_SESSION'`）拼错的风险。
2. **调用方式**：Pinia 是普通函数调用 `auth.setSession(x)`，有完整 TS 类型提示；Vuex 是 `this.$store.dispatch('setSession', x)`，字符串 action 名 + 无类型提示，重构易断。
3. **模块化**：Vuex 用 `modules` 嵌套 + 命名空间；Pinia 每个 store 独立 `defineStore`，天然扁平，组合更灵活。
4. **TS 一等公民**：Pinia 的 `state / getters / actions` 都有类型推导，`auth.token` 类型明确；Vuex 要配 `vuex-module-decorators` 等才能勉强有类型。

## 四、闭卷口诀

> 原理：`defineProperty` 改属性 → `Proxy` 代理对象（新增属性不用 `$set`）
> 写法：Options 分块（data/methods） → Setup 内聚（ref/函数写一起）
> 状态：Vuex 要 mutations 中转 → Pinia action 直接改
> 复用：mixin 隐式冲突 → composable（useXxx）显式清晰
> 根节点：Vue2 单根 → Vue3 多根（Fragment）
> 类型：Vue2 装饰器补丁 → Vue3 TS 一等公民

## 五、一句话总结（面试自述用）

Vue3 不是 Vue2 的小升级，是**响应式底层换 Proxy + API 风格换 Composition + 状态管理换 Pinia** 的三件套重构：底层解决了 Vue2 新增属性不响应、数组变化要 hack 的问题；上层让大组件逻辑内聚、TypeScript 体验从"补丁"变成"原生"。本项目全程用 `<script setup>` + Pinia + TS，就是这套新范式的完整落地。