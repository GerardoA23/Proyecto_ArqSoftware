package com.espearqsoftware.hashgenerator.infrastructure.messaging;

import com.espearqsoftware.hashgenerator.application.dto.FileProcessingMessage;
import com.espearqsoftware.hashgenerator.application.service.HashGenerationService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
@Slf4j
public class FileProcessingConsumer {

    private final HashGenerationService hashService;
    private final RabbitTemplate rabbitTemplate;

    private static final String FILE_EXCHANGE = "file.events";
    private static final String FILE_ENCRYPTION_ROUTING_KEY = "file.encryption";

    @RabbitListener(queues = "file.hash.queue")
    public void processFile(FileProcessingMessage message) {
        log.info("Received file for hash generation: fileId={}, filename={}", 
                message.getFileId(), message.getFilename());

        try {
            hashService.generateAndSaveHash(message);
            
            // Publish to next stage
            message.setStage("ENCRYPTION");
            rabbitTemplate.convertAndSend(FILE_EXCHANGE, FILE_ENCRYPTION_ROUTING_KEY, message);
            log.info("Published to encryption queue: fileId={}", message.getFileId());
            
            log.info("Hash generation completed: fileId={}", message.getFileId());

        } catch (Exception e) {
            log.error("Hash generation failed: fileId={}, error={}", 
                    message.getFileId(), e.getMessage(), e);
            throw new RuntimeException("Failed to generate hash", e);
        }
    }
}
