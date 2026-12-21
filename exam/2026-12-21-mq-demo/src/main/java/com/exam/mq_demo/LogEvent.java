package com.exam.mq_demo;

import java.time.LocalDateTime;

public record LogEvent(String action, Long taskId, String detail, LocalDateTime occurredAt) {

}
