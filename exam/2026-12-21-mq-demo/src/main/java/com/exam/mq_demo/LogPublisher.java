package com.exam.mq_demo;

import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;

@Service
public class LogPublisher {
    private final RabbitTemplate rabbitTemplate;

    public LogPublisher(RabbitTemplate t) {
        this.rabbitTemplate = t;
    }

    public void publish(String action, Long taskId, String detail) {
        LogEvent e = new LogEvent(action, taskId, detail, LocalDateTime.now());
        rabbitTemplate.convertAndSend(MqConfig.EXCHANGE, MqConfig.ROUTING_KEY, e);
    }
}