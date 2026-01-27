package com.espearqsoftware.coreapi.presentation.controller;

import com.espearqsoftware.coreapi.application.dto.file.FileListResponse;
import com.espearqsoftware.coreapi.application.dto.file.FileUploadRequest;
import com.espearqsoftware.coreapi.application.dto.file.FileUploadResponse;
import com.espearqsoftware.coreapi.application.dto.file.FileShareRequest;
import com.espearqsoftware.coreapi.application.dto.file.FileShareResponse;
import com.espearqsoftware.coreapi.application.dto.file.FileSharedNotification;
import com.espearqsoftware.coreapi.application.service.FileService;
import com.espearqsoftware.coreapi.infrastructure.security.UserContextService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.messaging.handler.annotation.MessageMapping;
import org.springframework.messaging.handler.annotation.SendTo;
import org.springframework.messaging.simp.SimpMessageHeaderAccessor;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.stereotype.Controller;

import java.security.Principal;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Controller
@RequiredArgsConstructor
@Slf4j
public class FileWebSocketController {

    private final FileService fileService;
    private final UserContextService userContextService;
    private final SimpMessagingTemplate messagingTemplate;
    private final com.espearqsoftware.coreapi.application.service.UserService userService;

    /**
     * Maneja la subida de archivos via WebSocket
     */
    @MessageMapping("/file/upload")
    @SendTo("/topic/file/uploaded")
    public FileUploadResponse uploadFile(@Valid FileUploadRequest request, Principal principal) {

        try {
            String userId = extractUserId(principal);
            FileUploadResponse response = fileService.uploadFile(request, userId);

            log.info("Archivo subido exitosamente via WebSocket: fileId={}", response.getFileId());
            return response;

        } catch (Exception e) {
            log.error("Error subiendo archivo via WebSocket: {}", e.getMessage(), e);
            throw e;
        }
    }

    /**
     * Obtiene la lista de archivos del usuario
     */
    @MessageMapping("/file/list")
    public void getUserFiles(SimpMessageHeaderAccessor headerAccessor, Principal principal) {

        try {
            String userId = extractUserId(principal);
            List<FileListResponse> files = fileService.getAllUserFiles(userId);

            messagingTemplate.convertAndSendToUser(
                    principal.getName(),
                    "/queue/files",
                    files
            );

            log.info("Enviados {} archivos al usuario via WebSocket", files.size());

        } catch (Exception e) {
            log.error("Error listando archivos via WebSocket: {}", e.getMessage(), e);
            sendErrorToUser(principal.getName(), "Error obteniendo archivos: " + e.getMessage());
        }
    }

    /**
     * Obtiene estadísticas de archivos del usuario
     */
    @MessageMapping("/file/stats")
    public void getFileStats(Principal principal) {

        try {
            String userId = extractUserId(principal);
            Map<String, Object> stats = fileService.getUserFileStats(userId);

            messagingTemplate.convertAndSendToUser(
                    principal.getName(),
                    "/queue/stats",
                    stats
            );

            log.info("Enviadas estadísticas de archivos al usuario via WebSocket: {} archivos, {} bytes", 
                    stats.get("totalFiles"), stats.get("totalSize"));

        } catch (Exception e) {
            log.error("Error obteniendo estadísticas de archivos via WebSocket: {}", e.getMessage(), e);
            sendErrorToUser(principal.getName(), "Error obteniendo estadísticas: " + e.getMessage());
        }
    }

    /**
     * Comparte archivo con otros usuarios
     */
    @MessageMapping("/file/share")
    public void shareFile(@Valid FileShareRequest request, Principal principal) {
        log.info("Solicitud de compartición de archivo via WebSocket del usuario: {} - fileId: {}, destinatarios: {}", 
                principal.getName(), request.getFileId(), request.getRecipientUsernames());

        try {
            String userId = extractUserId(principal);
            
            var fileMetadata = fileService.getFileById(request.getFileId().toString());
            if (fileMetadata == null) {
                sendErrorToUser(principal.getName(), "Archivo no encontrado: " + request.getFileId());
                return;
            }

            // Obtener datos del remitente una sola vez
            String senderKeycloakId = principal.getName();
            var senderUser = userService.getUserByKeycloakId(senderKeycloakId);
            
            String senderFullName = null;
            if (senderUser.getFirstName() != null && senderUser.getLastName() != null) {
                senderFullName = senderUser.getFirstName() + " " + senderUser.getLastName();
            } else if (senderUser.getFirstName() != null) {
                senderFullName = senderUser.getFirstName();
            } else if (senderUser.getLastName() != null) {
                senderFullName = senderUser.getLastName();
            } else {
                senderFullName = senderUser.getUsername();
            }

            // Enviar notificaciones en tiempo real solo a usuarios conectados
            for (String recipientUsername : request.getRecipientUsernames()) {
                try {
                    var recipientUser = userService.getUserByUsername(recipientUsername);
                    String recipientKeycloakId = recipientUser.getKeycloakId();
                    
                    log.info("Enviando notificación en tiempo real al usuario: {} (keycloakId: {})", 
                            recipientUsername, recipientKeycloakId);

                    FileSharedNotification notification = FileSharedNotification.builder()
                            .fileId(request.getFileId())
                            .filename(fileMetadata.getFilename())
                            .contentType(fileMetadata.getContentType())
                            .size(fileMetadata.getSize())
                            .sharedBy(senderFullName)
                            .sharedByEmail(senderUser.getEmail())
                            .message(request.getMessage())
                            .sharedAt(java.time.LocalDateTime.now())
                            .category(null)
                            .build();

                    messagingTemplate.convertAndSendToUser(
                            recipientKeycloakId,
                            "/queue/shared-files",
                            notification
                    );

                    log.info("Notificación en tiempo real enviada al usuario: {}", recipientUsername);
                } catch (Exception e) {
                    log.warn("No se pudo enviar la notificación al usuario {} (no conectado o error): {}", 
                            recipientUsername, e.getMessage());
                }
            }

            FileShareResponse response = FileShareResponse.builder()
                    .fileId(request.getFileId())
                    .filename(fileMetadata.getFilename())
                    .sharedBy(principal.getName())
                    .sharedWith(request.getRecipientUsernames())
                    .message(request.getMessage())
                    .sharedAt(java.time.LocalDateTime.now())
                    .success(true)
                    .build();

            messagingTemplate.convertAndSendToUser(
                    principal.getName(),
                    "/queue/share-result",
                    response
            );

            log.info("Archivo compartido exitosamente: {} con {} usuarios", 
                    fileMetadata.getFilename(), request.getRecipientUsernames().size());

        } catch (Exception e) {
            log.error("Error compartiendo archivo via WebSocket: {}", e.getMessage(), e);
            sendErrorToUser(principal.getName(), "Error compartiendo archivo: " + e.getMessage());
        }
    }

    private String extractUserId(Principal principal) {
        String userId = userContextService.getUserId();
        if (userId == null || userId.isEmpty()) {
            userId = principal.getName();
        }
        return userId;
    }

    private void sendErrorToUser(String username, String errorMessage) {
        Map<String, String> error = new HashMap<>();
        error.put("error", errorMessage);
        error.put("timestamp", java.time.LocalDateTime.now().toString());

        messagingTemplate.convertAndSendToUser(
                username,
                "/queue/errors",
                error
        );
    }
}
