-- V5: 建 operation_log 表（12-16 MQ 消费者落库目标，12-19 补建迁移文件归档）
-- 用 IF NOT EXISTS 保证幂等：表已由 12-16 在 DB 中创建，此文件供新人按文档重建
CREATE TABLE IF NOT EXISTS operation_log (
    id          BIGINT       NOT NULL AUTO_INCREMENT COMMENT '主键',
    action      VARCHAR(16)  NOT NULL COMMENT '操作类型 CREATE/UPDATE/DELETE',
    task_id     BIGINT       NULL     COMMENT '任务 id（删除后任务可能已不存在，允许 null）',
    operator_id BIGINT       NULL     COMMENT '操作人数字 id（会话用户名映射），可为 null',
    detail      VARCHAR(255) NULL     COMMENT '摘要：任务标题或删除结果说明',
    occurred_at DATETIME     NOT NULL COMMENT '事件发生时间（生产者时钟）',
    created_at  DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '落库时间（消费时刻）',
    PRIMARY KEY (id),
    KEY idx_operation_log_task_id (task_id),
    KEY idx_operation_log_occurred_at (occurred_at)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT '任务操作日志（MQ 消费落库）';