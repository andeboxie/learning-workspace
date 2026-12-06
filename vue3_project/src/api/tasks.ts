import axios from "axios";

const http = axios.create({
    baseURL: '/api',
    timeout: 5000,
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

export function fetchTasks(page: number, size: number): Promise<Task[]> {
    return http.get<Task[]>('/tasks', { params: { page, size } }).then((res) => res.data)
}

export function fetchCount(): Promise<number> {
    return http.get<number>('/tasks/count').then((res) => res.data)
}

export interface TaskPayload {
    userId: number
    title: string
    status: number
    description: string | null
}

export function fetchTaskById(id: number | string): Promise<Task> {
    return http.get<Task>(`/tasks/${id}`).then((res) => res.data)
}

export function createTask(payload: TaskPayload): Promise<number> {
    return http.post<number>('/tasks', payload).then((res) => res.data)
}

export function updateTask(id: number | string, payload: TaskPayload): Promise<Task> {
    return http.put<Task>(`/tasks/${id}`, payload).then((res) => res.data)
}