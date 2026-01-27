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

    /**
     * Escucha los mensajes de notificación de archivos y los reenvía a través de WebSocket
     */
    @RabbitListener(queues = RabbitMQConfig.FILE_NOTIFICATIONS_QUEUE)
    public void handleFileNotification(FileEventMessage message) {

        try {
            messagingTemplate.convertAndSend("/topic/file/notifications", message);

        } catch (Exception e) {
            log.error("Error procesando notificación de archivo: {}", e.getMessage(), e);
        }
    }
}
