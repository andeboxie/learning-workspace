package com.linguangang.project.dto;

/**
 * 创建任务请求（HTTP 契约）：不含 userId——任务属主由会话决定，不信任客户端声明
 */
public record CreateTaskRequest(String title, Integer status, String description) {
}
