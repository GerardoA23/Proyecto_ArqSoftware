package com.espearqsoftware.metadataextractor.infrastructure.messaging;

import com.espearqsoftware.metadataextractor.application.dto.FileProcessingMessage;
import com.espearqsoftware.metadataextractor.application.service.MetadataExtractionService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
@Slf4j
public class FileProcessingConsumer {

    private final MetadataExtractionService metadataExtractionService;
    private final RabbitTemplate rabbitTemplate;

    private static final String FILE_EXCHANGE = "file.events";
    private static final String FILE_HASH_ROUTING_KEY = "file.hash";

    @RabbitListener(queues = "file.processing.queue")
    public void processFile(FileProcessingMessage message) {
        log.info("Received file for metadata extraction: fileId={}, filename={}", 
                message.getFileId(), message.getFilename());

        try {
            // Extract metadata
            metadataExtractionService.extractAndSaveMetadata(message);

            // Publish to next stage
            publishToNextStage(message);

            log.info("Metadata extraction completed for fileId={}", message.getFileId());

        } catch (Exception e) {
            log.error("Error processing file metadata: fileId={}, error={}", 
                    message.getFileId(), e.getMessage(), e);
            throw new RuntimeException("Metadata extraction failed", e);
        }
    }

    private void publishToNextStage(FileProcessingMessage message) {
        message.setStage("HASH_GENERATION");
        rabbitTemplate.convertAndSend(FILE_EXCHANGE, FILE_HASH_ROUTING_KEY, message);
        log.info("Published to hash generation queue: fileId={}", message.getFileId());
    }
}
