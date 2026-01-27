package com.espearqsoftware.coreapi.presentation.controller;

import com.espearqsoftware.coreapi.application.dto.response.FileNotificationResponseDTO;
import com.espearqsoftware.coreapi.application.service.FileNotificationService;
import com.espearqsoftware.coreapi.infrastructure.security.UserContextService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;
import java.util.UUID;

@RestController
@RequestMapping("/api/notifications")
@RequiredArgsConstructor
@Slf4j
@Tag(name = "File Notifications", description = "File sharing notifications management")
public class FileNotificationController {

    private final FileNotificationService notificationService;
    private final UserContextService userContextService;

    /**
     * Obtener todas las notificaciones para el usuario actual
     */
    @GetMapping
    @PreAuthorize("isAuthenticated()")
    @Operation(summary = "Obtener todas las notificaciones", description = "Obtener todas las notificaciones de compartición de archivos para el usuario actual")
    public ResponseEntity<List<FileNotificationResponseDTO>> getAllNotifications() {
        String username = userContextService.getUsername();
        
        List<FileNotificationResponseDTO> notifications = notificationService.getNotificationsForUser(username);
        return ResponseEntity.ok(notifications);
    }

    /**
     * Obtener notificaciones no leídas para el usuario actual
     */
    @GetMapping("/unread")
    @PreAuthorize("isAuthenticated()")
    @Operation(summary = "Obtener notificaciones no leídas", description = "Obtener notificaciones de compartición de archivos no leídas para el usuario actual")
    public ResponseEntity<List<FileNotificationResponseDTO>> getUnreadNotifications() {
        String username = userContextService.getUsername();
        
        List<FileNotificationResponseDTO> notifications = notificationService.getUnreadNotificationsForUser(username);
        return ResponseEntity.ok(notifications);
    }

    /**
     * Obtener conteo de notificaciones no leídas para el usuario actual
     */
    @GetMapping("/unread/count")
    @PreAuthorize("isAuthenticated()")
    @Operation(summary = "Obtener conteo de notificaciones no leídas", description = "Obtener conteo de notificaciones de compartición de archivos no leídas para el usuario actual")
    public ResponseEntity<Map<String, Long>> getUnreadCount() {
        String username = userContextService.getUsername();
        
        long count = notificationService.getUnreadCount(username);
        return ResponseEntity.ok(Map.of("count", count));
    }

    /**
     * Marcar una notificación como leída
     */
    @PutMapping("/{id}/read")
    @PreAuthorize("isAuthenticated()")
    @Operation(summary = "Marcar como leída", description = "Marcar una notificación como leída")
    public ResponseEntity<Void> markAsRead(@PathVariable UUID id) {
        
        notificationService.markAsRead(id);
        return ResponseEntity.noContent().build();
    }

    /**
     * Marcar todas las notificaciones como leídas para el usuario actual
     */
    @PutMapping("/read-all")
    @PreAuthorize("isAuthenticated()")
    @Operation(summary = "Marcar todas como leídas", description = "Marcar todas las notificaciones como leídas para el usuario actual")
    public ResponseEntity<Void> markAllAsRead() {
        String username = userContextService.getUsername();
        
        notificationService.markAllAsRead(username);
        return ResponseEntity.noContent().build();
    }
}
