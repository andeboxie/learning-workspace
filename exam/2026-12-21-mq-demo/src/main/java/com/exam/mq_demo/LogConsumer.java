package com.exam.mq_demo;

import org.springframework.stereotype.Component;
import org.springframework.amqp.rabbit.annotation.RabbitListener;

import java.time.LocalDateTime;

@Component
public class LogConsumer {
    private final LogRepository repo;

    public LogConsumer(LogRepository r) {
        this.repo = r;
    }

    @RabbitListener(queues = MqConfig.QUEUE)
    public void consume(LogEvent event) {
        LogEntity entity = new LogEntity(null, event.action(), event.taskId(),
                event.detail(), event.occurredAt(), LocalDateTime.now());
        Long id = repo.insert(entity); // record 不可变，自增 id 从返回值取
        System.out.println("落库成功 id=" + id);
    }
}