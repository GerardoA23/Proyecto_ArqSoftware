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
public class FileEventMessage {

    private String fileId;
    private String filename;
    private String userId;
    private String status;
    private Long size;
    private LocalDateTime timestamp;
    private String eventType; // UPLOADED, COMPLETED, FAILED
}
