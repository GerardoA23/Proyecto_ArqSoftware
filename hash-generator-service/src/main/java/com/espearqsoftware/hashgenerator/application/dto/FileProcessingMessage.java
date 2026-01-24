package com.espearqsoftware.hashgenerator.application.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import java.io.Serializable;
import java.time.LocalDateTime;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class FileProcessingMessage implements Serializable {

    private String fileId;
    private String userId;
    private String filename;
    private String contentType;
    private Long size;
    private String stage;
    private Integer retryCount;
    private LocalDateTime timestamp;
    
    // For encryption/storage stages
    private byte[] originalFileData;
    private byte[] encryptedFileData;
    private String encryptedAesKey;
}
