package com.linguangang.project.service;

import java.time.LocalDateTime;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.stereotype.Service;

import com.linguangang.project.config.RabbitMqConfig;
import com.linguangang.project.model.TaskStatsNotifyEvent;

/**
 * 统计通知生产者（12-18）：TaskDailyStatsJob 统计完成后投递事件到 MQ，
 * 通知由下游消费者异步处理（发邮件/写快照），与统计任务解耦。
 */
@Service
public class TaskStatsNotifyPublisher {

    private static final Logger log = LoggerFactory.getLogger(TaskStatsNotifyPublisher.class);

    private final RabbitTemplate rabbitTemplate;

    public TaskStatsNotifyPublisher(RabbitTemplate rabbitTemplate) {
        this.rabbitTemplate = rabbitTemplate;
    }

    public void publish(int total, int addedToday, int completed, int incomplete, String statDate) {
        TaskStatsNotifyEvent event = new TaskStatsNotifyEvent(
                total, addedToday, completed, incomplete, statDate, LocalDateTime.now());
        rabbitTemplate.convertAndSend(
                RabbitMqConfig.NOTIFY_EXCHANGE, RabbitMqConfig.NOTIFY_ROUTING_KEY, event);
        log.info("统计通知已投递 MQ: date={}, total={}, added={}, completed={}, incomplete={}",
                statDate, total, addedToday, completed, incomplete);
    }
}