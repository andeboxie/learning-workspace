import { http, type ApiResponse } from './tasks'

// operation_log 表字段：task_id / operator_id 允许为 null（删除后任务不存在或会话映射缺失）
export interface OperationLog {
    id: number
    action: string // CREATE / UPDATE / DELETE
    taskId: number | null
    operatorId: number | null
    detail: string | null
    occurredAt: string // 事件发生时间（生产者时钟）
    createdAt: string // 落库时间（消费时刻）
}

export function fetchOperationLogs(page: number, size: number): Promise<OperationLog[]> {
    return http.get<ApiResponse<OperationLog[]>>('/operation-logs', { params: { page, size } }).then((res) => res.data.data)
}

export function fetchOperationLogCount(): Promise<number> {
    return http.get<ApiResponse<number>>('/operation-logs/count').then((res) => res.data.data)
}