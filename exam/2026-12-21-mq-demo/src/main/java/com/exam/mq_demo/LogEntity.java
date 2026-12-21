package com.exam.mq_demo;

import java.time.LocalDateTime;

public record LogEntity(Long id, String action, Long taskId, String detail,
        LocalDateTime occurredAt, LocalDateTime createdAt) {
}