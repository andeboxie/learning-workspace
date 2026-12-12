import axios from "axios";
import { getToken } from '../auth/token'
import { useAuthStore } from '../stores/auth'

export const http = axios.create({
    baseURL: '/api',
    timeout: 5000,
})

// 请求拦截器:本地有token则自动携带 Authorization 头
http.interceptors.request.use((config) => {
    const token = getToken()
    if (token) {
        config.headers.Authorization = `Bearer ${token}`
    }
    return config
})

// 响应拦截器：业务请求 401 清会话踢回登录页；登录接口自身 401 抛回页面展示错误信息
// 预登记坑：/auth/login 的 401 绝不能触发跳转，否则错误提示被吞且可能循环重定向
http.interceptors.response.use((response) => {
    return response
}, (error) => {
    const status = error?.response?.status
    const url: string = error?.config?.url ?? ''
    if (status === 401 && !url.includes('/auth/login')) {
        // 经 store 清会话（内存+存储同步），只清 localStorage 会留下幽灵登录态：
        // 守卫读 store 仍视为已登录，会把用户弹回 /tasks
        useAuthStore().clear()
        // hash 模式下改 hash 即触发路由跳转；不 import router，避免 api→router→页面→api 循环依赖
        window.location.href = '#/login'
    } else {
        // 其他错误信息展示
        return Promise.reject(error)
    }
})

export interface Task {
    id: number
    userId: number
    title: string
    status: number
    createdAt: string
    updatedAt: string | null
    description: string | null
}

// 统一返回体：后端成功响应包裹为 {code, message, data, timestamp}，错误体仍是 {message, code, timestamp}
export interface ApiResponse<T> {
    code: number
    message: string
    data: T
    timestamp: string
}

export function fetchTasks(page: number, size: number): Promise<Task[]> {
    return http.get<ApiResponse<Task[]>>('/tasks', { params: { page, size } }).then((res) => res.data.data)
}

export function fetchCount(): Promise<number> {
    return http.get<ApiResponse<number>>('/tasks/count').then((res) => res.data.data)
}

export interface TaskPayload {
    title: string
    status: number
    description: string | null
}

export function fetchTaskById(id: number | string): Promise<Task> {
    return http.get<ApiResponse<Task>>(`/tasks/${id}`).then((res) => res.data.data)
}

export function createTask(payload: TaskPayload): Promise<number> {
    return http.post<ApiResponse<number>>('/tasks', payload).then((res) => res.data.data)
}

export function updateTask(id: number | string, payload: TaskPayload): Promise<Task> {
    return http.put<ApiResponse<Task>>(`/tasks/${id}`, payload).then((res) => res.data.data)
}