package com.linguangang.project.config;

import com.fasterxml.jackson.databind.ObjectMapper;

import org.springframework.amqp.core.Binding;
import org.springframework.amqp.core.BindingBuilder;
import org.springframework.amqp.core.DirectExchange;
import org.springframework.amqp.core.ExchangeBuilder;
import org.springframework.amqp.core.Queue;
import org.springframework.amqp.core.QueueBuilder;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.amqp.rabbit.retry.MessageRecoverer;
import org.springframework.amqp.rabbit.retry.RepublishMessageRecoverer;
import org.springframework.amqp.support.converter.Jackson2JsonMessageConverter;
import org.springframework.amqp.support.converter.MessageConverter;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * RabbitMQ 拓扑与序列化配置：应用启动时自动声明交换机/队列/绑定，
 * 无需手动在管理台建队列；消息用 JSON 序列化（复用 Boot 的 ObjectMapper）
 */
@Configuration
public class RabbitMqConfig {

    /** 直连交换机：按 routing key 精确投递 */
    public static final String EXCHANGE = "task.log.exchange";

    /** 操作日志队列：12-16 消费者监听此队列落库 */
    public static final String QUEUE = "task.log.queue";

    /** 路由键：增删改共用一个 key，操作类型由消息体 action 字段区分 */
    public static final String ROUTING_KEY = "task.log";

    /** 死信交换机：重试耗尽的失败消息由 recoverer 转发到此交换机 */
    public static final String DLX = "task.log.dlx";

    /** 死信队列：存放消费失败的消息，不丢、不堵主队列 */
    public static final String DLQ = "task.log.queue.dlq";

    /** 死信路由键 */
    public static final String DLQ_ROUTING_KEY = "task.log.dlq";

    /** 通知交换机（12-18 结合场景）：统计完成后由定时任务投递统计通知 */
    public static final String NOTIFY_EXCHANGE = "task.notify.exchange";

    /** 通知队列（12-18）：消费者监听此队列处理统计通知 */
    public static final String NOTIFY_QUEUE = "task.notify.queue";

    /** 通知路由键 */
    public static final String NOTIFY_ROUTING_KEY = "task.stats";

    @Bean
    public Queue taskLogQueue() {
        // durable：Broker 重启后队列仍在
        return QueueBuilder.durable(QUEUE).build();
    }

    @Bean
    public DirectExchange taskLogExchange() {
        return ExchangeBuilder.directExchange(EXCHANGE).durable(true).build();
    }

    @Bean
    public Binding taskLogBinding() {
        return BindingBuilder.bind(taskLogQueue()).to(taskLogExchange()).with(ROUTING_KEY);
    }

    @Bean
    public MessageConverter jacksonMessageConverter(ObjectMapper objectMapper) {
        // RabbitTemplate 自动探测 MessageConverter Bean 并应用；注入 Boot 的 ObjectMapper
        // 以获得 JavaTimeModule 支持（LocalDateTime 序列化为 ISO 字符串而非数组）
        return new Jackson2JsonMessageConverter(objectMapper);
    }

    @Bean
    public DirectExchange taskLogDlx() {
        return ExchangeBuilder.directExchange(DLX).durable(true).build();
    }

    @Bean
    public Queue taskLogDlq() {
        return QueueBuilder.durable(DLQ).build();
    }

    @Bean
    public Binding taskLogDlqBinding() {
        return BindingBuilder.bind(taskLogDlq()).to(taskLogDlx()).with(DLQ_ROUTING_KEY);
    }

    /**
     * 重试耗尽后的恢复器：把失败消息重新投递到死信交换机，主队列消息正常 ack。
     * Spring Boot 自动检测 MessageRecoverer Bean 并关联到重试模板。
     */
    @Bean
    public MessageRecoverer republishMessageRecoverer(RabbitTemplate rabbitTemplate) {
        return new RepublishMessageRecoverer(rabbitTemplate, DLX, DLQ_ROUTING_KEY);
    }

    // —— 12-18 结合场景：统计通知拓扑（与 task.log 链路独立，互不影响）——

    @Bean
    public Queue taskNotifyQueue() {
        return QueueBuilder.durable(NOTIFY_QUEUE).build();
    }

    @Bean
    public DirectExchange taskNotifyExchange() {
        return ExchangeBuilder.directExchange(NOTIFY_EXCHANGE).durable(true).build();
    }

    @Bean
    public Binding taskNotifyBinding() {
        return BindingBuilder.bind(taskNotifyQueue()).to(taskNotifyExchange()).with(NOTIFY_ROUTING_KEY);
    }
}