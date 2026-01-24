package com.espearqsoftware.miniouploader.infrastructure.config;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.SerializationFeature;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import org.springframework.amqp.core.*;
import org.springframework.amqp.rabbit.connection.ConnectionFactory;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.amqp.support.converter.Jackson2JsonMessageConverter;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class RabbitMQConfig {

    public static final String FILE_EXCHANGE = "file.events";
    public static final String FILE_STORAGE_QUEUE = "file.storage.queue";
    public static final String FILE_STORAGE_DLQ = "file.storage.dlq";
    public static final String FILE_STORAGE_ROUTING_KEY = "file.storage";
    
    // Output routing key (for notifications - optional)
    public static final String FILE_NOTIFICATIONS_ROUTING_KEY = "file.notifications";

    @Bean
    public TopicExchange fileExchange() {
        return new TopicExchange(FILE_EXCHANGE);
    }

    @Bean
    public Queue fileStorageQueue() {
        return QueueBuilder.durable(FILE_STORAGE_QUEUE)
                .withArgument("x-dead-letter-exchange", FILE_EXCHANGE)
                .withArgument("x-dead-letter-routing-key", "file.storage.dlq")
                .build();
    }

    @Bean
    public Queue fileStorageDlq() {
        return QueueBuilder.durable(FILE_STORAGE_DLQ).build();
    }

    @Bean
    public Binding fileStorageBinding() {
        return BindingBuilder
                .bind(fileStorageQueue())
                .to(fileExchange())
                .with(FILE_STORAGE_ROUTING_KEY);
    }

    @Bean
    public Binding fileStorageDlqBinding() {
        return BindingBuilder
                .bind(fileStorageDlq())
                .to(fileExchange())
                .with("file.storage.dlq");
    }

    @Bean
    public Jackson2JsonMessageConverter messageConverter() {
        ObjectMapper objectMapper = new ObjectMapper();
        objectMapper.registerModule(new JavaTimeModule());
        objectMapper.disable(SerializationFeature.WRITE_DATES_AS_TIMESTAMPS);
        return new Jackson2JsonMessageConverter(objectMapper);
    }

    @Bean
    public RabbitTemplate rabbitTemplate(ConnectionFactory factory) {
        RabbitTemplate template = new RabbitTemplate(factory);
        template.setMessageConverter(messageConverter());
        return template;
    }
}
