package com.linguangang.project.model;

import java.time.LocalDateTime;

/**
 * 任务操作日志：写操作成功后由生产者投递 MQ，消费者（12-16）解析落库
 */
public record OperationLog(
        Long id,
        String action, // 操作类型：CREATE / UPDATE / DELETE
        Long taskId, // 任务 id
        Long operatorId, // 操作人数字 id（会话用户名映射），可为 null
        String detail, // 摘要：任务标题或删除结果说明
        LocalDateTime occurredAt, // 事件发生时间（服务端时钟）
        LocalDateTime createdAt) {

}
