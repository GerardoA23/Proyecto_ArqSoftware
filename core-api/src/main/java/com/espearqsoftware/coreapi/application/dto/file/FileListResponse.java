package com.espearqsoftware.coreapi.application.dto.file;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class FileListResponse {

    private String fileId;
    private String filename;
    private String contentType;
    private Long size;
    private String status;
    private String uploadDate;
    private String description;
    private String hash;
}
