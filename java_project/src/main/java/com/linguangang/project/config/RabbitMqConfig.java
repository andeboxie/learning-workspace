package com.linguangang.project.config;

import com.fasterxml.jackson.databind.ObjectMapper;

import org.springframework.amqp.core.Binding;
import org.springframework.amqp.core.BindingBuilder;
import org.springframework.amqp.core.DirectExchange;
import org.springframework.amqp.core.ExchangeBuilder;
import org.springframework.amqp.core.Queue;
import org.springframework.amqp.core.QueueBuilder;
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
}