package com.espearqsoftware.coreapi.infrastructure.messaging;

import com.espearqsoftware.coreapi.application.dto.file.FileEventMessage;
import com.espearqsoftware.coreapi.infrastructure.config.RabbitMQConfig;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
@Slf4j
public class FileEventConsumer {

    private final SimpMessagingTemplate messagingTemplate;

    // ============ RabbitMQ Listeners ============

    /**
     * Listen for file processing events and broadcast to all connected clients
     * DISABLED: This listener was consuming messages meant for metadata-extractor
     */
    // @RabbitListener(queues = RabbitMQConfig.FILE_PROCESSING_QUEUE)
    // public void handleFileProcessingEvent(FileEventMessage message) {
    //     log.info("Received file processing event: fileId={}, userId={}", 
    //             message.getFileId(), message.getUserId());
    //
    //     try {
    //         // Broadcast to all subscribers on /topic/file/notifications
    //         messagingTemplate.convertAndSend("/topic/file/notifications", message);
    //
    //         // Send to specific user
    //         messagingTemplate.convertAndSendToUser(
    //                 message.getUserId(),
    //                 "/queue/notifications",
    //                 message
    //         );
    //
    //         log.info("Broadcasted file processing notification: fileId={}", message.getFileId());
    //
    //     } catch (Exception e) {
    //         log.error("Error broadcasting file processing notification: {}", e.getMessage(), e);
    //     }
    // }

    /**
     * Listen for file notifications queue and broadcast to all connected clients
     */
    @RabbitListener(queues = RabbitMQConfig.FILE_NOTIFICATIONS_QUEUE)
    public void handleFileNotification(FileEventMessage message) {
        log.info("Received file notification: fileId={}, eventType={}", 
                message.getFileId(), message.getEventType());

        try {
            // Broadcast notification to all connected clients
            messagingTemplate.convertAndSend("/topic/file/notifications", message);

            log.info("Processed file notification: fileId={}, eventType={}", 
                    message.getFileId(), message.getEventType());

        } catch (Exception e) {
            log.error("Error processing file notification: {}", e.getMessage(), e);
        }
    }
}
