import { http, type ApiResponse } from './tasks'

// ES 文档字段，与后端 TaskDoc 对齐（12-23 建的 task_doc 索引）
export interface TaskDoc {
    id: number
    title: string
    content: string
    createdAt: string
}

// 按 title 关键词全文搜索：后端 GET /api/es/search?title=xxx，ES match 分词匹配
// 浏览器端 axios 对 params 会 encodeURIComponent（UTF-8），中文不会像 PS 5.1 那样损坏
export function searchTasks(keyword: string): Promise<TaskDoc[]> {
    return http.get<ApiResponse<TaskDoc[]>>('/es/search', { params: { title: keyword } }).then((res) => res.data.data)
}
