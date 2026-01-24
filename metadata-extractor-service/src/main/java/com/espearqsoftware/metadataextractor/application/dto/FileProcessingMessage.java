package com.espearqsoftware.metadataextractor.application.dto;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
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
@JsonIgnoreProperties(ignoreUnknown = true)
public class FileProcessingMessage implements Serializable {

    private String fileId;
    private String userId;
    private String filename;
    private String contentType;
    private Long size;
    private String stage;
    private Integer retryCount;
    private LocalDateTime timestamp;
}
