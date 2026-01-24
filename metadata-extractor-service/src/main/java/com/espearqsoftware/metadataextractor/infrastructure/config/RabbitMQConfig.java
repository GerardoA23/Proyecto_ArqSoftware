package com.espearqsoftware.metadataextractor.infrastructure.config;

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
    public static final String FILE_PROCESSING_QUEUE = "file.processing.queue";
    public static final String FILE_PROCESSING_DLQ = "file.processing.dlq";
    public static final String FILE_PROCESSING_ROUTING_KEY = "file.processing";
    
    // Output routing key (queue declared by hash-generator)
    public static final String FILE_HASH_ROUTING_KEY = "file.hash";

    @Bean
    public TopicExchange fileExchange() {
        return new TopicExchange(FILE_EXCHANGE);
    }

    @Bean
    public Queue fileProcessingQueue() {
        return QueueBuilder.durable(FILE_PROCESSING_QUEUE)
                .withArgument("x-dead-letter-exchange", FILE_EXCHANGE)
                .withArgument("x-dead-letter-routing-key", "file.processing.dlq")
                .build();
    }

    @Bean
    public Queue fileProcessingDlq() {
        return QueueBuilder.durable(FILE_PROCESSING_DLQ).build();
    }

    @Bean
    public Binding fileProcessingBinding() {
        return BindingBuilder
                .bind(fileProcessingQueue())
                .to(fileExchange())
                .with(FILE_PROCESSING_ROUTING_KEY);
    }

    @Bean
    public Binding fileProcessingDlqBinding() {
        return BindingBuilder
                .bind(fileProcessingDlq())
                .to(fileExchange())
                .with("file.processing.dlq");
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
