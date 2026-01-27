package com.espearqsoftware.coreapi.application.dto.response;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;
import java.util.UUID;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class FileNotificationResponseDTO {
    private UUID id;
    private UUID fileId;
    private String filename;
    private String contentType;
    private Long size;
    private String sharedBy;
    private String sharedByEmail;
    private String message;
    private Boolean read;
    private LocalDateTime sharedAt;
    private LocalDateTime readAt;
}
