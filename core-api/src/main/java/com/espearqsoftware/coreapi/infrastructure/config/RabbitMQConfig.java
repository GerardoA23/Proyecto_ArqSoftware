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
    
    // Exchange
    public static final String FILE_EXCHANGE = "file.events";
    public static final String FILE_DLX_EXCHANGE = "file.dlx";
    
    // Pipeline Queues
    public static final String FILE_PROCESSING_QUEUE = "file.processing.queue";
    public static final String FILE_HASH_QUEUE = "file.hash.queue";
    public static final String FILE_ENCRYPTION_QUEUE = "file.encryption.queue";
    public static final String FILE_STORAGE_QUEUE = "file.storage.queue";
    public static final String FILE_NOTIFICATIONS_QUEUE = "file.notifications.queue";
    
    // Dead Letter Queues
    public static final String FILE_PROCESSING_DLQ = "file.processing.dlq";
    public static final String FILE_HASH_DLQ = "file.hash.dlq";
    public static final String FILE_ENCRYPTION_DLQ = "file.encryption.dlq";
    public static final String FILE_STORAGE_DLQ = "file.storage.dlq";
    
    // Routing Keys
    public static final String FILE_PROCESSING_ROUTING_KEY = "file.processing";
    public static final String FILE_HASH_ROUTING_KEY = "file.hash";
    public static final String FILE_ENCRYPTION_ROUTING_KEY = "file.encryption";
    public static final String FILE_STORAGE_ROUTING_KEY = "file.storage";
    public static final String FILE_NOTIFICATIONS_ROUTING_KEY = "file.notifications";

    // ============ Exchanges ============

    // ============ Exchanges ============

    @Bean
    public TopicExchange fileExchange() {
        return new TopicExchange(FILE_EXCHANGE);
    }
    
    @Bean
    public DirectExchange deadLetterExchange() {
        return new DirectExchange(FILE_DLX_EXCHANGE);
    }

    // ============ Pipeline Queues with DLQ ============
    
    @Bean
    public Queue fileProcessingQueue() {
        return QueueBuilder.durable(FILE_PROCESSING_QUEUE)
                .withArgument("x-dead-letter-exchange", FILE_EXCHANGE)
                .withArgument("x-dead-letter-routing-key", FILE_PROCESSING_DLQ)
                .build();
    }
    
    @Bean
    public Queue fileHashQueue() {
        return QueueBuilder.durable(FILE_HASH_QUEUE)
                .withArgument("x-dead-letter-exchange", FILE_EXCHANGE)
                .withArgument("x-dead-letter-routing-key", FILE_HASH_DLQ)
                .build();
    }
    
    @Bean
    public Queue fileEncryptionQueue() {
        return QueueBuilder.durable(FILE_ENCRYPTION_QUEUE)
                .withArgument("x-dead-letter-exchange", FILE_EXCHANGE)
                .withArgument("x-dead-letter-routing-key", FILE_ENCRYPTION_DLQ)
                .build();
    }
    
    @Bean
    public Queue fileStorageQueue() {
        return QueueBuilder.durable(FILE_STORAGE_QUEUE)
                .withArgument("x-dead-letter-exchange", FILE_EXCHANGE)
                .withArgument("x-dead-letter-routing-key", FILE_STORAGE_DLQ)
                .build();
    }

    @Bean
    public Queue fileNotificationsQueue() {
        return QueueBuilder.durable(FILE_NOTIFICATIONS_QUEUE)
                .build();
    }
    
    // ============ Dead Letter Queues ============
    
    @Bean
    public Queue fileProcessingDLQ() {
        return QueueBuilder.durable(FILE_PROCESSING_DLQ).build();
    }
    
    @Bean
    public Queue fileHashDLQ() {
        return QueueBuilder.durable(FILE_HASH_DLQ).build();
    }
    
    @Bean
    public Queue fileEncryptionDLQ() {
        return QueueBuilder.durable(FILE_ENCRYPTION_DLQ).build();
    }
    
    @Bean
    public Queue fileStorageDLQ() {
        return QueueBuilder.durable(FILE_STORAGE_DLQ).build();
    }

    // ============ Bindings - Pipeline Queues ============

    // ============ Bindings - Pipeline Queues ============

    @Bean
    public Binding fileProcessingBinding() {
        return BindingBuilder
                .bind(fileProcessingQueue())
                .to(fileExchange())
                .with(FILE_PROCESSING_ROUTING_KEY);
    }
    
    @Bean
    public Binding fileHashBinding() {
        return BindingBuilder
                .bind(fileHashQueue())
                .to(fileExchange())
                .with(FILE_HASH_ROUTING_KEY);
    }
    
    @Bean
    public Binding fileEncryptionBinding() {
        return BindingBuilder
                .bind(fileEncryptionQueue())
                .to(fileExchange())
                .with(FILE_ENCRYPTION_ROUTING_KEY);
    }
    
    @Bean
    public Binding fileStorageBinding() {
        return BindingBuilder
                .bind(fileStorageQueue())
                .to(fileExchange())
                .with(FILE_STORAGE_ROUTING_KEY);
    }

    @Bean
    public Binding fileNotificationsBinding() {
        return BindingBuilder
                .bind(fileNotificationsQueue())
                .to(fileExchange())
                .with(FILE_NOTIFICATIONS_ROUTING_KEY);
    }
    
    // ============ Bindings - Dead Letter Queues ============
    
    @Bean
    public Binding fileProcessingDLQBinding() {
        return BindingBuilder
                .bind(fileProcessingDLQ())
                .to(deadLetterExchange())
                .with(FILE_PROCESSING_DLQ);
    }
    
    @Bean
    public Binding fileHashDLQBinding() {
        return BindingBuilder
                .bind(fileHashDLQ())
                .to(deadLetterExchange())
                .with(FILE_HASH_DLQ);
    }
    
    @Bean
    public Binding fileEncryptionDLQBinding() {
        return BindingBuilder
                .bind(fileEncryptionDLQ())
                .to(deadLetterExchange())
                .with(FILE_ENCRYPTION_DLQ);
    }
    
    @Bean
    public Binding fileStorageDLQBinding() {
        return BindingBuilder
                .bind(fileStorageDLQ())
                .to(deadLetterExchange())
                .with(FILE_STORAGE_DLQ);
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
