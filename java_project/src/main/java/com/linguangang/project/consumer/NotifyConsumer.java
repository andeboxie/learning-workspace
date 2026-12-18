package com.linguangang.project.consumer;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.stereotype.Component;

import com.linguangang.project.config.RabbitMqConfig;
import com.linguangang.project.model.TaskStatsNotifyEvent;

/**
 * 统计通知消费者（12-18）：监听 task.notify.queue，当前最小落地只打日志。
 * 后续可扩展为发邮件 / 写 task_daily_stats 快照表 / 推 WebSocket。
 * 消费失败走全局重试 + 死信队列（复用 RabbitMqConfig 的 MessageRecoverer）。
 */
@Component
public class NotifyConsumer {

    private static final Logger log = LoggerFactory.getLogger(NotifyConsumer.class);

    @RabbitListener(queues = RabbitMqConfig.NOTIFY_QUEUE)
    public void onMessage(TaskStatsNotifyEvent event) {
        log.info("收到统计通知: date={}, total={}, added={}, completed={}, incomplete={}",
                event.statDate(), event.total(), event.addedToday(), event.completed(), event.incomplete());
        // TODO 后续：发邮件 / 写快照表，当前先打日志完成链路打通
    }
}