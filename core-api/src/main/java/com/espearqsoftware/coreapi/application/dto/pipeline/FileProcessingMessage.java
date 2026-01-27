package com.espearqsoftware.coreapi.application.dto.pipeline;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import java.time.LocalDateTime;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class FileProcessingMessage {

    private String fileId;
    private String userId;
    private String filename;
    private String contentType;
    private Long size;
    private String stage;
    private Integer retryCount;
    private LocalDateTime timestamp;
    
    private byte[] originalFileData;
    private byte[] encryptedFileData;
    private String encryptedAesKey;
    
    private String originalMinioPath;
    private String encryptedMinioPath;
}
