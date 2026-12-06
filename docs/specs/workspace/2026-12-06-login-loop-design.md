# 登录闭环实现计划（12-06 计划欠账）

> **For agentic workers:** 按任务逐个执行，步骤用 `- [ ]` 勾选跟踪；每步 2-5 分钟粒度，先写码、再验证、后提交。

**Goal:** 实现 Vue3 登录页 + 路由守卫 + 完整登出闭环（方案 C），后端补 logout 端点。
**Architecture:** 自底向上四连提交：后端端点 → 前端 token 基建 → 登录 UI 层 → 验收归档。token 存 localStorage，401 兜底由 axios 响应拦截器统一处理。
**Tech Stack:** Spring Boot（既有 auth-core 组件）、Vue3 + vue-router（hash 模式）+ axios、@ui 组件库。
**设计依据:** docs/specs/workspace/2026-12-06-login-loop-design.md

## 文件清单

| 动作 | 文件 | 职责 |
|---|---|---|
| 修改 | java_project/src/main/java/com/linguangang/project/controller/AuthController.java | 新增 logout 端点 |
| 新建 | vue3_project/src/auth/token.ts | localStorage 会话读写清（纯函数） |
| 修改 | vue3_project/src/api/tasks.ts | 加请求/响应拦截器并导出共用实例 |
| 新建 | vue3_project/src/api/auth.ts | login/logout HTTP 调用 |
| 修改 | vue3_project/src/router/index.ts | /login 路由 + beforeEach 守卫 |
| 新建 | vue3_project/src/pages/Login.vue | 登录页（@ui 四件套） |
| 修改 | vue3_project/src/App.vue | 导航登录态（登出按钮/登录链接） |

---

### Task 1: 后端 logout 端点

**Files:** Modify `AuthController.java`

- [ ] **Step 1.1** import 区（第 7 行起）补两个 import：

```java
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.RequestHeader;
```

- [ ] **Step 1.2** login 方法后、类结束花括号前新增（不复用拦截器 token 提取逻辑是为了保持控制器自包含；`Bearer ` 固定 7 字符，与 AuthInterceptor 同规则）：

```java
    /**
     * 登出：拦截器已先行校验 token 有效性；成功返回 204 无内容
     */
    @PostMapping("/logout")
    public ResponseEntity<Void> logout(@RequestHeader("Authorization") String authorization) {
        String token = authorization.substring(7).trim();
        authFacade.logout(token);
        return ResponseEntity.noContent().build();
    }
```

注意：WebConfig 不加放行（让拦截器先校验）；组件层 logout 幂等（token 不存在正常返回），但失效 token 到不了控制器。

- [ ] **Step 1.3** 重启后端（后端改动必须重启）：

```powershell
cd F:\project\learning-workspace\java_project
mvn spring-boot:run
```

预期：启动日志无 ERROR，8080 端口监听。

- [ ] **Step 1.4** B 系列验收（PowerShell 另开窗口，工作区根目录执行）。先建 `docs/sql/login.json`（顺带补 Q3 文件喂参实操）：

```json
{"username":"admin","password":"admin123"}
```

```powershell
# B1 前置：登录拿 token（文件喂参法）
curl.exe -X POST http://localhost:8080/api/auth/login -H "Content-Type: application/json" -d "@docs/sql/login.json"
# 预期：{"token":"...","userId":"admin","expireTime":"..."}
```

```powershell
# B1：合法 token 登出（<token> 替换为上面返回值）——预登记坑：别把 <token> 原样发出去
curl.exe -i -X POST http://localhost:8080/api/auth/logout -H "Authorization: Bearer <token>"
# 预期：HTTP/1.1 204

# B1 续：旧 token 复访业务接口——session 真销毁的证据
curl.exe -i http://localhost:8080/api/tasks -H "Authorization: Bearer <token>"
# 预期：HTTP/1.1 401，{"message":"token 不存在或已失效",...}

# B2：无 token 登出
curl.exe -i -X POST http://localhost:8080/api/auth/logout
# 预期：HTTP/1.1 401，{"message":"缺少 Authorization: Bearer 头",...}
```

- [ ] **Step 1.5** 提交：

```powershell
git add java_project/src/main/java/com/linguangang/project/controller/AuthController.java
git commit -m "feat(java_project): 新增logout端点，复用拦截器校验，204语义"
```

---

### Task 2: token 模块 + axios 拦截器

**Files:** Create `vue3_project/src/auth/token.ts`；Modify `vue3_project/src/api/tasks.ts`；Create `vue3_project/src/api/auth.ts`

- [ ] **Step 2.1** 新建 token.ts（纯函数、零依赖，守卫与拦截器共用）：

```typescript F:\project\learning-workspace\vue3_project\src\auth\token.ts
// 登录会话在 localStorage 的唯一键
const AUTH_STORAGE_KEY = 'task-app-auth'

// 与后端 LoginResponse 字段一一对应
export interface AuthSession {
    token: string
    userId: string
    expireTime: string
}

export function saveSession(session: AuthSession): void {
    localStorage.setItem(AUTH_STORAGE_KEY, JSON.stringify(session))
}

export function getSession(): AuthSession | null {
    const raw = localStorage.getItem(AUTH_STORAGE_KEY)
    if (!raw) {
        return null
    }
    try {
        return JSON.parse(raw) as AuthSession
    } catch {
        // 存量脏数据（非 JSON）按无会话处理并清掉
        clearSession()
        return null
    }
}

export function getToken(): string | null {
    return getSession()?.token ?? null
}

export function hasToken(): boolean {
    return getToken() !== null
}

export function clearSession(): void {
    localStorage.removeItem(AUTH_STORAGE_KEY)
}
```

- [ ] **Step 2.2** 改 tasks.ts：保留原 `TaskDto`/`fetchTasks` 不动，实例名沿用 `api` 并导出，加两组拦截器。完整文件如下（对比原文件的差异仅：token 导入、两组拦截器、`export { api }`）：

```typescript
import axios from "axios";
import { getToken, clearSession } from '../auth/token'

// 项目统一 axios 实例：任务与登录/登出接口共用，拦截器对两者一致生效
const api = axios.create({
    baseURL: '/api',
    timeout: 5000,
});

// 请求拦截器：本地有 token 则自动携带 Authorization 头
api.interceptors.request.use((config) => {
    const token = getToken()
    if (token) {
        config.headers.Authorization = `Bearer ${token}`
    }
    return config
});

// 响应拦截器：业务请求 401 清会话踢回登录页；登录接口自身 401 抛回页面展示错误信息
// 预登记坑：/auth/login 的 401 绝不能触发跳转，否则错误提示被吞且可能循环重定向
api.interceptors.response.use(
    (response) => response,
    (error) => {
        const status = error?.response?.status
        const url: string = error?.config?.url ?? ''
        if (status === 401 && !url.includes('/auth/login')) {
            clearSession()
            // hash 模式下改 hash 即触发路由跳转；不 import router，避免 api→router→页面→api 循环依赖
            window.location.hash = '#/login'
        }
        return Promise.reject(error)
    }
);

export { api };

export interface TaskDto {
    id: number;
    userId: number;
    title: string;
    status: number;
    createdAt: string;
    updatedAt: string;
    description: string | null;
}

export function fetchTasks() {
    return api.get<TaskDto[]>('/tasks').then((res) => res.data);
}
```

- [ ] **Step 2.3** 新建 auth.ts（共用 tasks.ts 的 api 实例，logout 自动带 token 头）：

```typescript F:\project\learning-workspace\vue3_project\src\api\auth.ts
import { api } from './tasks'
import type { AuthSession } from '../auth/token'

export interface LoginPayload {
    username: string
    password: string
}

export function login(payload: LoginPayload): Promise<AuthSession> {
    return api.post<AuthSession>('/auth/login', payload).then((res) => res.data)
}

// 登出成功后端返回 204 无内容；token 已失效时由响应拦截器统一踢回登录页
export function logout(): Promise<void> {
    return api.post('/auth/logout').then(() => undefined)
}
```

- [ ] **Step 2.4** 类型检查（vue3_project 无独立 type-check 脚本，直接跑 vue-tsc）：

```powershell
cd F:\project\learning-workspace\vue3_project
pnpm exec vue-tsc -b
```

预期：无输出（零错误）。此时页面行为与改动前一致（无 token、无守卫），可安全提交。

- [ ] **Step 2.5** 提交：

```powershell
git add vue3_project/src/auth/token.ts vue3_project/src/api/tasks.ts vue3_project/src/api/auth.ts
git commit -m "feat(vue3_project): token存取模块+axios拦截器，401清会话踢回登录页"
```

---

### Task 3: 登录页 + 路由守卫 + 导航登录态

**Files:** Create `vue3_project/src/pages/Login.vue`；Modify `vue3_project/src/router/index.ts`；Modify `vue3_project/src/App.vue`

- [ ] **Step 3.1** 新建 Login.vue（写法照 TaskForm：`type` 而非 `interface` 对齐 FormProps 的 `Record<string, unknown>`；rules 按字段名注册在 Form；错误信息走 `errorMsg` ref；Button 用 `native-type="submit"`）：

```vue F:\project\learning-workspace\vue3_project\src\pages\Login.vue
<script setup lang="ts">
import { ref } from 'vue'
import { useRouter } from 'vue-router'
import { login } from '../api/auth'
import { saveSession } from '../auth/token'
import Form from '@ui/components/form/Form.vue'
import FormItem from '@ui/components/form/FormItem.vue'
import Input from '@ui/components/input/Input.vue'
import Button from '@ui/components/button/Button.vue'

const router = useRouter()

// 表单本地状态：username 预填默认账号，便于验收
type LoginFormState = {
  username: string
  password: string
}

const form = ref<LoginFormState>({ username: 'admin', password: '' })

// 校验规则按字段名注册在 Form 上（组件库设计：Form 统一持有规则注册表）
const formRules = {
  username: [{ required: true, message: '用户名必填' }],
  password: [{ required: true, message: '密码必填' }],
}

const errorMsg = ref('')
const saving = ref(false)

async function submit() {
  if (!form.value.username.trim() || !form.value.password) {
    errorMsg.value = '用户名与密码均必填'
    return
  }
  saving.value = true
  errorMsg.value = ''
  try {
    const session = await login({ username: form.value.username, password: form.value.password })
    saveSession(session)
    router.push('/tasks')
  } catch (err) {
    // 登录接口 401 不触发拦截器跳转（响应拦截器已排除），错误直接抛到这里展示
    const message = (err as { response?: { data?: { message?: string } } })?.response?.data?.message
    errorMsg.value = message ?? '登录失败，请稍后重试'
  } finally {
    saving.value = false
  }
}
</script>

<template>
  <div class="login-page">
    <h2>登录</h2>
    <p v-if="errorMsg" class="error">{{ errorMsg }}</p>
    <Form @submit="submit" :model="form" :rules="formRules">
      <FormItem label="用户名" name="username" required>
        <Input v-model.trim="form.username" type="text" />
      </FormItem>
      <FormItem label="密码" name="password" required>
        <Input v-model="form.password" type="password" />
      </FormItem>
      <div class="actions">
        <Button native-type="submit" :disabled="saving">登录</Button>
      </div>
    </Form>
  </div>
</template>

<style scoped>
.login-page {
  max-width: 360px;
  margin: 0 auto;
  padding: 24px;
}

.actions {
  margin-top: 12px;
}

.error {
  color: #d33;
}
</style>
```

- [ ] **Step 3.2** 改 router/index.ts（新增守卫与 /login 路由，既有 4 条路由不动）：

```typescript
import { createRouter, createWebHashHistory } from 'vue-router'
import TaskList from '../pages/TaskList.vue'
import { hasToken } from '../auth/token'

const router = createRouter({
    history: createWebHashHistory(),
    routes: [
        { path: '/', redirect: 'tasks' },
        { path: '/tasks', name: 'tasks-list', component: TaskList },
        { path: '/tasks/new', name: 'task-create', component: () => import('../pages/TaskForm.vue') },
        { path: '/tasks/:id/edit', name: 'task-edit', component: () => import('../pages/TaskForm.vue') },
        { path: '/login', name: 'login', component: () => import('../pages/Login.vue') },
    ],
})

// 全局守卫：未登录只允许去登录页；已登录访问登录页回任务列表
// 免检名单即 /login 自身（结构性放行，对应后端 excludePathPatterns 同款坑）
router.beforeEach((to) => {
    const loggedIn = hasToken()
    if (!loggedIn && to.path !== '/login') {
        return { path: '/login' }
    }
    if (loggedIn && to.path === '/login') {
        return { path: '/tasks' }
    }
    return true
})

export default router
```

- [ ] **Step 3.3** 改 App.vue（script 增加登录态；nav 增加登出/登录项）：

```vue
<script setup lang="ts">
import { ref, watch } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { hasToken, clearSession } from './auth/token'
import { logout } from './api/auth'
import PageLayout from '@ui/layouts/PageLayout.vue'
import NavLink from '@ui/layouts/NavLink.vue'

const route = useRoute()
const router = useRouter()

// 登录态仅驱动导航展示；localStorage 非响应式，借路由跳转必然触发的 fullPath 变化刷新读取
const loggedIn = ref(hasToken())
watch(() => route.fullPath, () => {
  loggedIn.value = hasToken()
})

// 登出：优先调后端销毁会话；无论成败本地必清并回登录页（后端不可达时本地登出兜底）
async function onLogout() {
  try {
    await logout()
  } catch {
    // 会话已失效或后端不可达时忽略，由本地清理兜底
  }
  clearSession()
  router.push('/login')
}
</script>
```

template 的 `<template #nav>` 内追加（既有两个 NavLink 不动）：

```vue
      <template v-if="loggedIn">
        <button class="logout-btn" @click="onLogout">登出</button>
      </template>
      <template v-else>
        <NavLink to="/login">登录</NavLink>
      </template>
```

style 区追加：

```css
.logout-btn {
  border: none;
  background: none;
  color: #409eff;
  cursor: pointer;
  padding: 0;
  font-size: inherit;
}
```

- [ ] **Step 3.4** 类型检查：`pnpm exec vue-tsc -b`，预期零错误。
- [ ] **Step 3.5** 提交：

```powershell
git add vue3_project/src/pages/Login.vue vue3_project/src/router/index.ts vue3_project/src/App.vue
git commit -m "feat(vue3_project): 登录页+路由守卫+导航登录态，登录闭环前端补全"
```

---

### Task 4: 前端验收 F1-F6 + T1

前置：后端运行中（Task 1 已重启）、前端 dev server 运行中（改了前端代码需确认 vite 已热更，若改过 vite.config 才需重启；本计划不改）。

- [ ] **F1 未登录访问**：新开无痕窗口（确保 localStorage 为空）打开 `http://localhost:5173/` → 手动访问 `#/tasks` → 预期被守卫重定向到 `#/login`。
- [ ] **F4 错误密码**：admin / wrong-pass 提交 → 预期页面显示后端 message（用户名或密码错误），**停留在登录页不跳转**。
- [ ] **F2 正常登录**：admin / admin123 → 预期跳 `#/tasks`，任务列表正常加载。
- [ ] **F3 刷新**：F5 键刷新页面 → 预期仍在 `#/tasks`（localStorage 生效，不回登录页）。
- [ ] **F5 会话失效踢回**：重启后端（内存 token 全失效）→ 前端刷新停留在 `#/tasks`（守卫只看 token 有无会放行）→ 列表请求 401 → 预期拦截器自动清 token 踢回 `#/login`。
- [ ] **F6 登出闭环**：重新登录 → 点导航"登出" → 预期跳 `#/login` → 手动改地址栏 `#/tasks` → 预期被守卫拦回 `#/login`；再到终端复用 B1 命令拿新 token 验证后端会话确实已销毁。
- [ ] **T1**：`pnpm exec vue-tsc -b` 全绿。

---

### Task 5: 归档销账

- [ ] 日报 `docs/daily/2026-12-06（12-06 计划欠账·登录闭环）.md`（命名沿用当日已有两份的风格）：记录范围决策 C、三连代码提交哈希、验收证据（B1/B2/F1-F6/T1）、预登记坑三则（守卫免检名单、登录 401 不跳转、拦截器用 location.href 避免循环依赖）。
- [ ] 提交：

```powershell
git add "docs/daily/2026-12-06（12-06 计划欠账·登录闭环）.md" "docs/specs/workspace/2026-12-06-login-loop-design.md" docs/sql/login.json
git commit -m "docs: 登录闭环验收归档（12-06 欠账销账），Q3 文件喂参实操结案"
```