package com.espearqsoftware.hashgenerator.infrastructure.config;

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
    public static final String FILE_HASH_QUEUE = "file.hash.queue";
    public static final String FILE_HASH_DLQ = "file.hash.dlq";
    public static final String FILE_HASH_ROUTING_KEY = "file.hash";
    
    // Output routing key (queue declared by encryptor)
    public static final String FILE_ENCRYPTION_ROUTING_KEY = "file.encryption";

    @Bean
    public TopicExchange fileExchange() {
        return new TopicExchange(FILE_EXCHANGE);
    }

    @Bean
    public Queue fileHashQueue() {
        return QueueBuilder.durable(FILE_HASH_QUEUE)
                .withArgument("x-dead-letter-exchange", FILE_EXCHANGE)
                .withArgument("x-dead-letter-routing-key", "file.hash.dlq")
                .build();
    }

    @Bean
    public Queue fileHashDlq() {
        return QueueBuilder.durable(FILE_HASH_DLQ).build();
    }

    @Bean
    public Binding fileHashBinding() {
        return BindingBuilder
                .bind(fileHashQueue())
                .to(fileExchange())
                .with(FILE_HASH_ROUTING_KEY);
    }

    @Bean
    public Binding fileHashDlqBinding() {
        return BindingBuilder
                .bind(fileHashDlq())
                .to(fileExchange())
                .with("file.hash.dlq");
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
