package com.espearqsoftware.coreapi.application.service;

import com.espearqsoftware.coreapi.application.dto.response.FileNotificationResponseDTO;
import com.espearqsoftware.coreapi.domain.entity.FileNotificationEntity;
import com.espearqsoftware.coreapi.domain.repository.FileNotificationRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
@Slf4j
public class FileNotificationService {

    private final FileNotificationRepository notificationRepository;

    /**
     * Crear una nueva notificación de archivo
     */
    @Transactional
    public FileNotificationEntity createNotification(
            UUID fileId,
            String filename,
            String contentType,
            Long size,
            String sharedByUsername,
            String sharedByEmail,
            String recipientUsername,
            String message
    ) {
        FileNotificationEntity notification = FileNotificationEntity.builder()
                .fileId(fileId)
                .filename(filename)
                .contentType(contentType)
                .size(size)
                .sharedByUsername(sharedByUsername)
                .sharedByEmail(sharedByEmail)
                .recipientUsername(recipientUsername)
                .message(message)
                .isRead(false)
                .build();

        FileNotificationEntity saved = notificationRepository.save(notification);
        log.info("Notificación de archivo creada: {} para el destinatario: {}", saved.getId(), recipientUsername);
        return saved;
    }

    /**
     * Obtener todas las notificaciones para un usuario
     */
    @Transactional(readOnly = true)
    public List<FileNotificationResponseDTO> getNotificationsForUser(String username) {
        List<FileNotificationEntity> notifications = 
            notificationRepository.findByRecipientUsernameOrderByCreatedAtDesc(username);
        
        log.info("Recuperadas {} notificaciones para el usuario: {}", notifications.size(), username);
        return notifications.stream()
                .map(this::toDTO)
                .collect(Collectors.toList());
    }

    /**
     * Obtener notificaciones no leídas para un usuario
     */
    @Transactional(readOnly = true)
    public List<FileNotificationResponseDTO> getUnreadNotificationsForUser(String username) {
        List<FileNotificationEntity> notifications = 
            notificationRepository.findByRecipientUsernameAndIsReadFalseOrderByCreatedAtDesc(username);
        
        log.info("Recuperadas {} notificaciones no leídas para el usuario: {}", notifications.size(), username);
        return notifications.stream()
                .map(this::toDTO)
                .collect(Collectors.toList());
    }

    /**
     * Obtener el conteo de notificaciones no leídas para un usuario
     */
    @Transactional(readOnly = true)
    public long getUnreadCount(String username) {
        return notificationRepository.countByRecipientUsernameAndIsReadFalse(username);
    }

    /**
     * Marcar una notificación como leída
     */
    @Transactional
    public void markAsRead(UUID notificationId) {
        notificationRepository.markAsRead(notificationId, LocalDateTime.now());
        log.info("Notificación marcada como leída: {}", notificationId);
    }

    /**
     * Marcar todas las notificaciones como leídas para un usuario
     */
    @Transactional
    public void markAllAsRead(String username) {
        notificationRepository.markAllAsReadByRecipient(username, LocalDateTime.now());
        log.info("Todas las notificaciones marcadas como leídas para el usuario: {}", username);
    }

    /**
     * Convertir entidad a DTO
     */
    private FileNotificationResponseDTO toDTO(FileNotificationEntity entity) {
        return FileNotificationResponseDTO.builder()
                .id(entity.getId())
                .fileId(entity.getFileId())
                .filename(entity.getFilename())
                .contentType(entity.getContentType())
                .size(entity.getSize())
                .sharedBy(entity.getSharedByUsername())
                .sharedByEmail(entity.getSharedByEmail())
                .message(entity.getMessage())
                .read(entity.getIsRead())
                .sharedAt(entity.getCreatedAt())
                .readAt(entity.getReadAt())
                .build();
    }
}
