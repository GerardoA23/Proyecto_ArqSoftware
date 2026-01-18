package com.espearqsoftware.coreapi.application.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;
import java.util.Map;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class FileMetadataDTO {

    private String id;
    private String fileName;
    private String originalFileName;
    private String contentType;
    private Long fileSize;
    private String minioUrl;
    private String uploadedBy;
    private Map<String, Object> customMetadata;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
}
