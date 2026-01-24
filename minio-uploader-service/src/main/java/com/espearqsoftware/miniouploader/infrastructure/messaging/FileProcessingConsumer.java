package com.espearqsoftware.miniouploader.infrastructure.messaging;

import com.espearqsoftware.miniouploader.application.dto.FileProcessingMessage;
import com.espearqsoftware.miniouploader.application.service.MinioUploadService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
@Slf4j
public class FileProcessingConsumer {

    private final MinioUploadService minioUploadService;
    private final RabbitTemplate rabbitTemplate;

    private static final String FILE_EXCHANGE = "file.events";
    private static final String FILE_NOTIFICATIONS_ROUTING_KEY = "file.notifications";

    @RabbitListener(queues = "file.storage.queue")
    public void processFile(FileProcessingMessage message) {
        log.info("Received file for storage: fileId={}, filename={}",
                message.getFileId(), message.getFilename());

        try {
            minioUploadService.uploadFiles(message);

            // Publish to notifications
            message.setStage("COMPLETED");
            message.setEventType("FILE_COMPLETED");
            message.setEncryptedFileData(null); // Clear large data
            message.setOriginalFileData(null);
            rabbitTemplate.convertAndSend(FILE_EXCHANGE, FILE_NOTIFICATIONS_ROUTING_KEY, message);

            log.info("Storage completed: fileId={}", message.getFileId());

        } catch (Exception e) {
            log.error("Storage failed: fileId={}, error={}",
                    message.getFileId(), e.getMessage(), e);
            throw new RuntimeException("Failed to upload to MinIO", e);
        }
    }
}
