import { defineStore } from 'pinia'
import { getSession, saveSession, clearSession, type AuthSession } from '../auth/token'

// 会话状态层：Pinia 响应式视图包装 token.ts 持久层，后者仍是唯一持久化真相
// 依赖纪律：本文件只 import token.ts，不 import api 层，保证 tasks.ts→store→token 单向无环
export const useAuthStore = defineStore('auth', {
    state: () => ({
        // 初始化即从 localStorage 复活会话，刷新页面登录态不丢
        session: getSession(),
    }),
    getters: {
        isLoggedIn: (state) => state.session !== null,
        token: (state) => state.session?.token ?? null,
        userId: (state) => state.session?.userId ?? null,
        expireTime: (state) => state.session?.expireTime ?? null,
    },
    actions: {
        // 登录成功：内存与存储同步写入
        setSession(session: AuthSession) {
            this.session = session
            saveSession(session)
        },
        // 登出/401 踢出：双层同步清空，杜绝"内存还在、存储已空"的幽灵登录态
        clear() {
            this.session = null
            clearSession()
        },
    },
})
