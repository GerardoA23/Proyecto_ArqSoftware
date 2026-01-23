package com.espearqsoftware.coreapi.infrastructure.config;

import org.springframework.amqp.core.*;
import org.springframework.amqp.rabbit.connection.ConnectionFactory;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.amqp.support.converter.Jackson2JsonMessageConverter;
import org.springframework.amqp.support.converter.MessageConverter;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class RabbitMQConfig {

    // ============ Constants ============
    public static final String FILE_EXCHANGE = "file.events";
    public static final String FILE_PROCESSING_QUEUE = "file.processing.queue";
    public static final String FILE_PROCESSING_ROUTING_KEY = "file.processing";
    public static final String FILE_NOTIFICATIONS_QUEUE = "file.notifications.queue";
    public static final String FILE_NOTIFICATIONS_ROUTING_KEY = "file.notifications";

    // ============ Exchange ============

    @Bean
    public TopicExchange fileExchange() {
        return new TopicExchange(FILE_EXCHANGE);
    }

    // ============ Queues ============

    @Bean
    public Queue fileProcessingQueue() {
        return QueueBuilder.durable(FILE_PROCESSING_QUEUE)
                .withArgument("x-message-ttl", 3600000) // 1 hour TTL
                .build();
    }

    @Bean
    public Queue fileNotificationsQueue() {
        return QueueBuilder.durable(FILE_NOTIFICATIONS_QUEUE)
                .withArgument("x-message-ttl", 3600000) // 1 hour TTL
                .build();
    }

    // ============ Bindings ============

    @Bean
    public Binding fileProcessingBinding() {
        return BindingBuilder
                .bind(fileProcessingQueue())
                .to(fileExchange())
                .with(FILE_PROCESSING_ROUTING_KEY);
    }

    @Bean
    public Binding fileNotificationsBinding() {
        return BindingBuilder
                .bind(fileNotificationsQueue())
                .to(fileExchange())
                .with(FILE_NOTIFICATIONS_ROUTING_KEY);
    }

    // ============ Message Converter ============

    @Bean
    public MessageConverter messageConverter() {
        return new Jackson2JsonMessageConverter();
    }

    // ============ RabbitTemplate ============

    @Bean
    public RabbitTemplate rabbitTemplate(ConnectionFactory connectionFactory) {
        RabbitTemplate template = new RabbitTemplate(connectionFactory);
        template.setMessageConverter(messageConverter());
        return template;
    }
}
