package com.espearqsoftware.metadataextractor.domain.entity;

import lombok.Data;
import lombok.Builder;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.mapping.Document;
import org.springframework.data.mongodb.core.index.Indexed;
import java.time.LocalDateTime;
import java.util.Map;

@Document(collection = "file_metadata")
@Data
@Builder
public class FileMetadata {

    @Id
    private String id;

    @Indexed(unique = true)
    private String fileId;

    private String filename;
    private String contentType;
    private Long size;

    @Indexed
    private String userId;

    @Indexed
    private LocalDateTime processedAt;

    private Map<String, Object> additionalMetadata;
    private ImageMetadata imageMetadata;
    private DocumentMetadata documentMetadata;
    private VideoMetadata videoMetadata;

    @Data
    @Builder
    public static class ImageMetadata {
        private Integer width;
        private Integer height;
        private String cameraModel;
        private String cameraManufacturer;
        private LocalDateTime captureDate;
        private GpsMetadata gpsMetadata;
    }

    @Data
    @Builder
    public static class GpsMetadata {
        private Double latitude;
        private Double longitude;
        private Double altitude;
    }

    @Data
    @Builder
    public static class DocumentMetadata {
        private String author;
        private String title;
        private String subject;
        private LocalDateTime creationDate;
        private LocalDateTime modificationDate;
        private Integer pageCount;
        private String language;
    }

    @Data
    @Builder
    public static class VideoMetadata {
        private String codec;
        private Integer durationSeconds;
        private Integer width;
        private Integer height;
        private Double frameRate;
        private Long bitrate;
    }
}
