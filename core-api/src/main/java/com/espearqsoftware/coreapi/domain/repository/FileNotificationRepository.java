package com.espearqsoftware.coreapi.domain.repository;

import com.espearqsoftware.coreapi.domain.entity.FileNotificationEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

@Repository
public interface FileNotificationRepository extends JpaRepository<FileNotificationEntity, UUID> {

    /**
     * Encontrar notificaciones para un destinatario específico
     */
    List<FileNotificationEntity> findByRecipientUsernameOrderByCreatedAtDesc(String recipientUsername);

    /**
     * Encontrar notificaciones no leídas para un destinatario específico
     */
    List<FileNotificationEntity> findByRecipientUsernameAndIsReadFalseOrderByCreatedAtDesc(String recipientUsername);

    /**
     * Contar notificaciones no leídas para un destinatario específico
     */
    long countByRecipientUsernameAndIsReadFalse(String recipientUsername);

    /**
     * Marcar una notificación como leída
     */
    @Modifying
    @Query("UPDATE FileNotificationEntity f SET f.isRead = true, f.readAt = :readAt WHERE f.id = :id")
    void markAsRead(@Param("id") UUID id, @Param("readAt") LocalDateTime readAt);

    /**
     * Marcar todas las notificaciones como leídas para un destinatario específico
     */
    @Modifying
    @Query("UPDATE FileNotificationEntity f SET f.isRead = true, f.readAt = :readAt WHERE f.recipientUsername = :username AND f.isRead = false")
    void markAllAsReadByRecipient(@Param("username") String username, @Param("readAt") LocalDateTime readAt);

    /**
     * Eliminar notificaciones leídas antiguas (limpieza)
     */
    @Modifying
    @Query("DELETE FROM FileNotificationEntity f WHERE f.isRead = true AND f.readAt < :cutoffDate")
    void deleteOldReadNotifications(@Param("cutoffDate") LocalDateTime cutoffDate);
}
