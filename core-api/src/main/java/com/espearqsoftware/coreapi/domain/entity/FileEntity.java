package com.espearqsoftware.coreapi.domain.entity;

import jakarta.persistence.*;
import lombok.*;
import java.time.LocalDateTime;
import java.util.UUID;

@Entity
@Table(name = "files", indexes = {
    @Index(name = "idx_user_id", columnList = "user_id"),
    @Index(name = "idx_hash", columnList = "hash"),
    @Index(name = "idx_status", columnList = "status"),
    @Index(name = "idx_upload_date", columnList = "upload_date")
})
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class FileEntity {

    // ============ Constants ============
    public static final int FILENAME_MAX_LENGTH = 255;
    public static final int HASH_LENGTH = 64;
    public static final int CONTENT_TYPE_MAX_LENGTH = 100;

    // ============ Primary Key ============
    @Id
    @Column(length = 36)
    private String id;

    // ============ Properties ============
    @Column(nullable = false, length = FILENAME_MAX_LENGTH)
    private String filename;

    @Column(name = "content_type", nullable = false, length = CONTENT_TYPE_MAX_LENGTH)
    private String contentType;

    @Column(nullable = false)
    private Long size;

    @Column(name = "upload_date", nullable = false)
    private LocalDateTime uploadDate;

    @Column(name = "user_id", nullable = false, length = 36)
    private String userId;

    @Column(name = "file_data", nullable = false, columnDefinition = "bytea")
    private byte[] fileData;

    @Column(length = HASH_LENGTH)
    private String hash;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    @Builder.Default
    private FileStatus status = FileStatus.PENDING;

    @Column(name = "description", length = 500)
    private String description;

    @Column(name = "tags", length = 500)
    private String tags;

    // ============ Pipeline Fields ============
    
    @Column(name = "original_url", length = 500)
    private String originalUrl;
    
    @Column(name = "encrypted_url", length = 500)
    private String encryptedUrl;
    
    @Column(name = "encrypted_aes_key", columnDefinition = "text")
    private String encryptedAesKey;
    
    @Column(name = "processing_started_at")
    private LocalDateTime processingStartedAt;
    
    @Column(name = "processing_completed_at")
    private LocalDateTime processingCompletedAt;
    
    @Column(name = "current_pipeline_stage", length = 50)
    private String currentPipelineStage;

    // ============ Lifecycle ============
    @PrePersist
    protected void onCreate() {
        if (id == null) {
            id = UUID.randomUUID().toString();
        }
        if (uploadDate == null) {
            uploadDate = LocalDateTime.now();
        }
    }

    // ============ Business Methods ============
    public void markAsCompleted() {
        this.status = FileStatus.COMPLETED;
    }

    public void markAsFailed() {
        this.status = FileStatus.FAILED;
    }

    public boolean isCompleted() {
        return status == FileStatus.COMPLETED;
    }

    public boolean isPending() {
        return status == FileStatus.PENDING;
    }

    public boolean isFailed() {
        return status == FileStatus.FAILED;
    }
    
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
        this.currentPipelineStage = "COMPLETED";
    }
}
