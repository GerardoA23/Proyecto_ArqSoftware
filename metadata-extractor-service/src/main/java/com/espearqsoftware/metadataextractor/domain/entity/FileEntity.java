package com.espearqsoftware.metadataextractor.domain.entity;

import jakarta.persistence.*;
import lombok.*;
import java.time.LocalDateTime;

@Entity
@Table(name = "files")
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class FileEntity {

    @Id
    @Column(length = 36)
    private String id;

    @Column(nullable = false, length = 255)
    private String filename;

    @Column(name = "content_type", nullable = false, length = 100)
    private String contentType;

    @Column(nullable = false)
    private Long size;

    @Column(name = "upload_date", nullable = false)
    private LocalDateTime uploadDate;

    @Column(name = "user_id", nullable = false, length = 36)
    private String userId;

    @Basic(fetch = FetchType.LAZY)
    @Column(name = "file_data", nullable = false)
    private byte[] fileData;

    @Column(length = 64)
    private String hash;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private FileStatus status;

    @Column(length = 500)
    private String description;

    @Column(length = 500)
    private String tags;

    // Pipeline fields
    @Column(name = "original_url", length = 500)
    private String originalUrl;

    @Column(name = "encrypted_url", length = 500)
    private String encryptedUrl;

    @Column(name = "encrypted_aes_key", columnDefinition = "TEXT")
    private String encryptedAesKey;

    @Column(name = "processing_started_at")
    private LocalDateTime processingStartedAt;

    @Column(name = "processing_completed_at")
    private LocalDateTime processingCompletedAt;

    @Column(name = "current_pipeline_stage", length = 50)
    private String currentPipelineStage;

    public enum FileStatus {
        PENDING, PROCESSING, COMPLETED, FAILED
    }

    // ============ Business Methods ============
    
    public void markAsProcessing(String stage) {
        this.status = FileStatus.PROCESSING;
        this.currentPipelineStage = stage;
        if (this.processingStartedAt == null) {
            this.processingStartedAt = LocalDateTime.now();
        }
    }

    public void markCompletedWithUrls(String originalUrl, String encryptedUrl) {
        this.status = FileStatus.COMPLETED;
        this.originalUrl = originalUrl;
        this.encryptedUrl = encryptedUrl;
        this.processingCompletedAt = LocalDateTime.now();
        this.fileData = null; // Free space
    }

    public void markAsFailed() {
        this.status = FileStatus.FAILED;
        this.processingCompletedAt = LocalDateTime.now();
    }
}
