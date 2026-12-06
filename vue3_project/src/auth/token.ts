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