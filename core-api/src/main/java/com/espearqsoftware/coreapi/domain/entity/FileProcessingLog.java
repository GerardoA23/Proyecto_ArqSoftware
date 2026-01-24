package com.espearqsoftware.coreapi.domain.entity;

import jakarta.persistence.*;
import lombok.*;
import java.time.LocalDateTime;
import java.util.UUID;

@Entity
@Table(name = "file_processing_logs", indexes = {
    @Index(name = "idx_file_id", columnList = "file_id"),
    @Index(name = "idx_stage", columnList = "stage"),
    @Index(name = "idx_status", columnList = "status"),
    @Index(name = "idx_created_at", columnList = "created_at")
})
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class FileProcessingLog {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "file_id", nullable = false, length = 36)
    private String fileId;

    @Column(name = "stage", nullable = false, length = 50)
    private String stage; // METADATA_EXTRACTION, HASH_GENERATION, ENCRYPTION, STORAGE

    @Column(name = "status", nullable = false, length = 20)
    @Enumerated(EnumType.STRING)
    private ProcessingStatus status;

    @Column(name = "message", columnDefinition = "text")
    private String message;

    @Column(name = "error_details", columnDefinition = "text")
    private String errorDetails;

    @Column(name = "processing_time_ms")
    private Long processingTimeMs;

    @Column(name = "retry_count")
    @Builder.Default
    private Integer retryCount = 0;

    @Column(name = "created_at", nullable = false)
    private LocalDateTime createdAt;

    @Column(name = "completed_at")
    private LocalDateTime completedAt;

    // ============ Lifecycle ============
    @PrePersist
    protected void onCreate() {
        if (createdAt == null) {
            createdAt = LocalDateTime.now();
        }
    }

    // ============ Business Methods ============
    public void markAsCompleted(String message) {
        this.status = ProcessingStatus.SUCCESS;
        this.message = message;
        this.completedAt = LocalDateTime.now();
        if (this.createdAt != null) {
            this.processingTimeMs = java.time.Duration.between(createdAt, completedAt).toMillis();
        }
    }

    public void markAsFailed(String error, String details) {
        this.status = ProcessingStatus.FAILED;
        this.message = error;
        this.errorDetails = details;
        this.completedAt = LocalDateTime.now();
        if (this.createdAt != null) {
            this.processingTimeMs = java.time.Duration.between(createdAt, completedAt).toMillis();
        }
    }

    public void incrementRetry() {
        this.retryCount++;
    }

    public enum ProcessingStatus {
        PENDING,
        IN_PROGRESS,
        SUCCESS,
        FAILED,
        RETRYING
    }
}
