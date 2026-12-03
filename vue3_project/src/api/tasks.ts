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