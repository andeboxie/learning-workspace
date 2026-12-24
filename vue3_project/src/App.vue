<script setup lang="ts">
import { ref, watch } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { hasToken, clearSession } from './auth/token'
import { logout } from './api/auth'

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

<template>
  <nav class="nav">
    <router-link to="/tasks">任务列表</router-link>
    <router-link to="/tasks/new">新增任务</router-link>
    <router-link to="/operation-logs">操作日志</router-link>
    <router-link to="/search">任务搜索</router-link>
    <template v-if="loggedIn">
      <button class="logout-btn" @click="onLogout">登出</button>
    </template>
    <template v-else>
      <router-link to="/login">登录</router-link>
    </template>
  </nav>
  <router-view />
</template>

<style scoped>
.nav {
  padding: 12px 24px;
  border-bottom: 1px solid #eee;
}

.nav a {
  margin-right: 16px;
  text-decoration: none;
  color: #42b883;
}

.nav a.router-link-active {
  font-weight: bold;
}

.logout-btn {
  border: none;
  background: none;
  padding: 0;
  font-size: inherit;
  cursor: pointer;
  color: #42b883;
}
</style>
