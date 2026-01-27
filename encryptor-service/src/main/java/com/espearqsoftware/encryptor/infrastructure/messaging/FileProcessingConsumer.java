package com.espearqsoftware.encryptor.infrastructure.messaging;

import com.espearqsoftware.encryptor.application.dto.FileProcessingMessage;
import com.espearqsoftware.encryptor.application.service.EncryptionService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
@Slf4j
public class FileProcessingConsumer {

    private final EncryptionService encryptionService;
    private final RabbitTemplate rabbitTemplate;

    private static final String FILE_EXCHANGE = "file.events";
    private static final String FILE_STORAGE_ROUTING_KEY = "file.storage";

    @RabbitListener(queues = "file.encryption.queue")
    public void processFile(FileProcessingMessage message) {
        log.info("Received file for encryption: fileId={}, filename={}",
                message.getFileId(), message.getFilename());

        try {
            byte[] encryptedData = encryptionService.encryptFile(message);

            // Publish to next stage
            message.setStage("STORAGE");
            message.setEncryptedFileData(encryptedData);
            rabbitTemplate.convertAndSend(FILE_EXCHANGE, FILE_STORAGE_ROUTING_KEY, message);

            log.info("Encryption completed: fileId={}", message.getFileId());

        } catch (Exception e) {
            log.error("Encryption failed: fileId={}, error={}",
                    message.getFileId(), e.getMessage(), e);
            throw new RuntimeException("Failed to encrypt file", e);
        }
    }

    /**
     * Consumer para desencriptar archivos
     */
    @RabbitListener(queues = "file.decryption.queue")
    public void processDecryption(FileProcessingMessage message) {
        log.info("Received file for decryption: fileId={}, filename={}",
                message.getFileId(), message.getFilename());

        try {
            byte[] decryptedData = encryptionService.decryptFile(message);

            message.setStage("DECRYPTED");
            message.setOriginalFileData(decryptedData);
            message.setEncryptedFileData(null);
            rabbitTemplate.convertAndSend(FILE_EXCHANGE, "file.decrypted", message);

            log.info("Decryption completed: fileId={}", message.getFileId());

        } catch (Exception e) {
            log.error("Decryption failed: fileId={}, error={}",
                    message.getFileId(), e.getMessage(), e);
            throw new RuntimeException("Failed to decrypt file", e);
        }
    }
}
