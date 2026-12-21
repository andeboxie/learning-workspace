package com.exam.mq_demo;

import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Bean;
import org.springframework.amqp.core.*;
import org.springframework.amqp.support.converter.Jackson2JsonMessageConverter;
import org.springframework.amqp.support.converter.MessageConverter;
import com.fasterxml.jackson.databind.ObjectMapper;

/**
 * 配置类，用于配置 RabbitMQ 相关的 Bean
 */
@Configuration
public class MqConfig {
    public static final String QUEUE = "demo.log.queue";
    public static final String EXCHANGE = "demo.log.exchange";
    public static final String ROUTING_KEY = "demo.log";

    @Bean
    public Queue logQueue() {
        return QueueBuilder.durable(QUEUE).build();
    }

    @Bean
    public DirectExchange logExchange() {
        return ExchangeBuilder.directExchange(EXCHANGE).durable(true).build();
    }

    @Bean
    public Binding logBinding() {
        return BindingBuilder.bind(logQueue()).to(logExchange()).with(ROUTING_KEY);
    }

    @Bean // JSON 序列化：LocalDateTime 变成 ISO 字符串，否则是数组
    public MessageConverter jsonConverter(ObjectMapper om) {
        return new Jackson2JsonMessageConverter(om);
    }
}