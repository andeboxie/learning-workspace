import { http } from './tasks'
import type { AuthSession } from '../auth/token'

export interface LoginPayload {
    username: string
    password: string
}

export function login(payload: LoginPayload): Promise<AuthSession> {
    return http.post<AuthSession>('/auth/login', payload).then((res) => res.data)
}

// 登出成功后端返回 204 无内容；token 已失效时由响应拦截器统一踢回登录页
export function logout(): Promise<void> {
    return http.post('/auth/logout').then(() => undefined)
}