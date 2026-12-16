package com.linguangang.project.consumer;

import java.time.LocalDateTime;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import com.linguangang.project.config.RabbitMqConfig;
import com.linguangang.project.model.OperationLog;
import com.linguangang.project.model.OperationLogEvent;
import com.linguangang.project.repository.OperationLogRepository;

/**
 * 操作日志消费者：监听 task.log.queue，解析 OperationLogEvent 消息并落库。
 * 生产者投递的消息体是 OperationLogEvent，此处转换为数据库实体 OperationLog 后落库。
 */
@Component
public class OperationLogConsumer {
    private static final Logger log = LoggerFactory.getLogger(OperationLogConsumer.class);

    private final OperationLogRepository operationLogRepository;

    @Value("${app.mq.simulate-fail:false}")
    private boolean simulateFail;

    public OperationLogConsumer(OperationLogRepository operationLogRepository) {
        this.operationLogRepository = operationLogRepository;
    }

    @RabbitListener(queues = RabbitMqConfig.QUEUE)
    public void consume(OperationLogEvent event) {
        log.info("收到操作日志消息: action={}, taskId={}, operatorId={}",
                event.action(), event.taskId(), event.operatorId());
        // 模拟消费失败：开关打开时抛异常，触发重试（配置 max-attempts=3），耗尽后进死信队列
        if (simulateFail) {
            log.warn("模拟消费异常，触发重试: action={}, taskId={}", event.action(), event.taskId());
            throw new RuntimeException("模拟消费失败，用于验证重试与死信队列");
        }
        // 消息体转落库实体：id 留空由数据库自增，createdAt 取消费时刻
        OperationLog entity = new OperationLog(null, event.action(), event.taskId(),
                event.operatorId(), event.detail(), event.occurredAt(), LocalDateTime.now());
        // insert 返回数据库自增主键；record 不可变，必须用返回值而非 entity.id()
        Long logId = operationLogRepository.insert(entity);
        log.info("操作日志已落库: id={}, action={}", logId, event.action());
    }
}
