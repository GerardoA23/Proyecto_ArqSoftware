package com.espearqsoftware.encryptor.infrastructure.config;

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
    public static final String FILE_ENCRYPTION_QUEUE = "file.encryption.queue";
    public static final String FILE_ENCRYPTION_DLQ = "file.encryption.dlq";
    public static final String FILE_ENCRYPTION_ROUTING_KEY = "file.encryption";
    
    // Decryption queue
    public static final String FILE_DECRYPTION_QUEUE = "file.decryption.queue";
    public static final String FILE_DECRYPTION_DLQ = "file.decryption.dlq";
    public static final String FILE_DECRYPTION_ROUTING_KEY = "file.decryption";
    
    // Output routing key (queue declared by minio-uploader)
    public static final String FILE_STORAGE_ROUTING_KEY = "file.storage";

    @Bean
    public TopicExchange fileExchange() {
        return new TopicExchange(FILE_EXCHANGE);
    }

    @Bean
    public Queue fileEncryptionQueue() {
        return QueueBuilder.durable(FILE_ENCRYPTION_QUEUE)
                .withArgument("x-dead-letter-exchange", FILE_EXCHANGE)
                .withArgument("x-dead-letter-routing-key", "file.encryption.dlq")
                .build();
    }

    @Bean
    public Queue fileEncryptionDlq() {
        return QueueBuilder.durable(FILE_ENCRYPTION_DLQ).build();
    }

    @Bean
    public Binding fileEncryptionBinding() {
        return BindingBuilder
                .bind(fileEncryptionQueue())
                .to(fileExchange())
                .with(FILE_ENCRYPTION_ROUTING_KEY);
    }

    @Bean
    public Binding fileEncryptionDlqBinding() {
        return BindingBuilder
                .bind(fileEncryptionDlq())
                .to(fileExchange())
                .with("file.encryption.dlq");
    }

    @Bean
    public Queue fileDecryptionQueue() {
        return QueueBuilder.durable(FILE_DECRYPTION_QUEUE)
                .withArgument("x-dead-letter-exchange", FILE_EXCHANGE)
                .withArgument("x-dead-letter-routing-key", "file.decryption.dlq")
                .build();
    }

    @Bean
    public Queue fileDecryptionDlq() {
        return QueueBuilder.durable(FILE_DECRYPTION_DLQ).build();
    }

    @Bean
    public Binding fileDecryptionBinding() {
        return BindingBuilder
                .bind(fileDecryptionQueue())
                .to(fileExchange())
                .with(FILE_DECRYPTION_ROUTING_KEY);
    }

    @Bean
    public Binding fileDecryptionDlqBinding() {
        return BindingBuilder
                .bind(fileDecryptionDlq())
                .to(fileExchange())
                .with("file.decryption.dlq");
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
