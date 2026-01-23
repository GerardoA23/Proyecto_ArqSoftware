package com.espearqsoftware.coreapi.application.dto.file;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import java.time.LocalDateTime;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class FileUploadResponse {

    private String fileId;
    private String filename;
    private String contentType;
    private Long size;
    private String status;
    private LocalDateTime uploadDate;
    private String userId;
    private String hash;
}
