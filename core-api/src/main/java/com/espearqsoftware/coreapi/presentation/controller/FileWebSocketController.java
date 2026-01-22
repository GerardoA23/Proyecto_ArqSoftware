package com.espearqsoftware.coreapi.presentation.controller;

import com.espearqsoftware.coreapi.application.dto.file.FileListResponse;
import com.espearqsoftware.coreapi.application.dto.file.FileUploadRequest;
import com.espearqsoftware.coreapi.application.dto.file.FileUploadResponse;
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

    // ============ WebSocket Handlers ============

    /**
     * Handle file upload via WebSocket
     * Endpoint: /app/file/upload
     * Response: /topic/file/uploaded
     */
    @MessageMapping("/file/upload")
    @SendTo("/topic/file/uploaded")
    public FileUploadResponse uploadFile(@Valid FileUploadRequest request, Principal principal) {
        log.info("WebSocket file upload request from user: {}", principal.getName());

        try {
            String userId = extractUserId(principal);
            FileUploadResponse response = fileService.uploadFile(request, userId);

            log.info("File uploaded successfully via WebSocket: fileId={}", response.getFileId());
            return response;

        } catch (Exception e) {
            log.error("Error uploading file via WebSocket: {}", e.getMessage(), e);
            throw e;
        }
    }

    /**
     * Get user files list
     * Endpoint: /app/file/list
     * Response: /user/queue/files
     */
    @MessageMapping("/file/list")
    public void getUserFiles(SimpMessageHeaderAccessor headerAccessor, Principal principal) {
        log.info("WebSocket request to list files from user: {}", principal.getName());

        try {
            String userId = extractUserId(principal);
            List<FileListResponse> files = fileService.getAllUserFiles(userId);

            // Send response to specific user
            messagingTemplate.convertAndSendToUser(
                    principal.getName(),
                    "/queue/files",
                    files
            );

            log.info("Sent {} files to user via WebSocket", files.size());

        } catch (Exception e) {
            log.error("Error listing files via WebSocket: {}", e.getMessage(), e);
            sendErrorToUser(principal.getName(), "Error fetching files: " + e.getMessage());
        }
    }

    /**
     * Get file statistics
     * Endpoint: /app/file/stats
     * Response: /user/queue/stats
     */
    @MessageMapping("/file/stats")
    public void getFileStats(Principal principal) {
        log.info("WebSocket request for file stats from user: {}", principal.getName());

        try {
            String userId = extractUserId(principal);
            long fileCount = fileService.getUserFileCount(userId);
            long totalSize = fileService.getUserTotalFileSize(userId);

            Map<String, Object> stats = new HashMap<>();
            stats.put("fileCount", fileCount);
            stats.put("totalSize", totalSize);
            stats.put("totalSizeMB", totalSize / (1024.0 * 1024.0));

            messagingTemplate.convertAndSendToUser(
                    principal.getName(),
                    "/queue/stats",
                    stats
            );

            log.info("Sent file stats to user via WebSocket: {} files, {} bytes", fileCount, totalSize);

        } catch (Exception e) {
            log.error("Error getting file stats via WebSocket: {}", e.getMessage(), e);
            sendErrorToUser(principal.getName(), "Error fetching stats: " + e.getMessage());
        }
    }

    // ============ Private Methods ============

    private String extractUserId(Principal principal) {
        // For Keycloak JWT, the principal name is the username
        // We need to get the actual userId from the context
        String userId = userContextService.getUserId();
        if (userId == null) {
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
