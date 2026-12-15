package com.linguangang.project.service;

import java.time.LocalDateTime;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.stereotype.Service;

import com.linguangang.project.config.RabbitMqConfig;
import com.linguangang.project.model.OperationLogEvent;

/**
 * 操作日志生产者：TaskController 写操作成功后投递事件到 MQ
 */
@Service
public class OperationLogPublisher {

    private static final Logger log = LoggerFactory.getLogger(OperationLogPublisher.class);

    private final RabbitTemplate rabbitTemplate;

    public OperationLogPublisher(RabbitTemplate rabbitTemplate) {
        this.rabbitTemplate = rabbitTemplate;
    }

    /**
     * 投递操作日志事件；发送即忘，publisher confirm 确认机制属 12-16 ack 主题再议
     */
    public void publish(String action, Long taskId, Long operatorId, String detail) {
        OperationLogEvent event = new OperationLogEvent(action, taskId, operatorId, detail, LocalDateTime.now());
        rabbitTemplate.convertAndSend(RabbitMqConfig.EXCHANGE, RabbitMqConfig.ROUTING_KEY, event);
        log.info("操作日志已投递 MQ: action={}, taskId={}, operatorId={}, detail={}", action, taskId, operatorId, detail);
    }
}