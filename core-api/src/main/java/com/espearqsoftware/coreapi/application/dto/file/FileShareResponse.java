package com.espearqsoftware.coreapi.application.dto.file;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

/**
 * Respuesta DTO para compartir archivos
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class FileShareResponse {

    private UUID fileId;
    private String filename;
    private String sharedBy;
    private List<String> sharedWith;
    private String message;
    private LocalDateTime sharedAt;
    private boolean success;
    private String errorMessage;
}
