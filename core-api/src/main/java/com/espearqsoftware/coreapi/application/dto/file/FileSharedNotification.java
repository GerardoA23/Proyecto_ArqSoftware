package com.espearqsoftware.coreapi.application.dto.file;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;
import java.util.UUID;

/**
 * Notificación DTO para archivos compartidos
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class FileSharedNotification {

    private UUID fileId;
    private String filename;
    private String contentType;
    private Long size;
    private String sharedBy;
    private String sharedByEmail;
    private String message;
    private LocalDateTime sharedAt;
    private String category;
}
