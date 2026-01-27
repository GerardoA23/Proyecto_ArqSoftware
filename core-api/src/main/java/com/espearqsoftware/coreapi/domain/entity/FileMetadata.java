package com.espearqsoftware.coreapi.domain.entity;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.springframework.data.annotation.CreatedDate;
import org.springframework.data.annotation.Id;
import org.springframework.data.annotation.LastModifiedDate;
import org.springframework.data.mongodb.core.mapping.Document;

import java.time.LocalDateTime;
import java.util.Map;

@Document(collection = "file_metadata")
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class FileMetadata {

    @Id
    private String id;

    private String fileId;
    
    private String fileName;
    
    private String originalFileName;
    
    private String contentType;
    
    private Long fileSize;
    
    private String minioObjectName;
    
    private String minioUrl;
    
    private String uploadedBy;
    
    private Map<String, Object> customMetadata;
    
    private ImageMetadata imageMetadata;
    
    private DocumentMetadata documentMetadata;
    
    private VideoMetadata videoMetadata;
    
    @CreatedDate
    private LocalDateTime createdAt;
    
    @LastModifiedDate
    private LocalDateTime updatedAt;
    
    private LocalDateTime extractedAt;
    
    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class ImageMetadata {
        private Integer width;
        private Integer height;
        private String cameraModel;
        private String dateTimeTaken;
        private Double latitude;
        private Double longitude;
        private String orientation;
        private Integer dpi;
    }
    
    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class DocumentMetadata {
        private String author;
        private String title;
        private String subject;
        private String keywords;
        private Integer pageCount;
        private String creationDate;
        private String modificationDate;
        private String producer;
        private String creator;
    }
    
    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class VideoMetadata {
        private Integer durationSeconds;
        private String codec;
        private Integer width;
        private Integer height;
        private Double frameRate;
        private Long bitrate;
    }
}
