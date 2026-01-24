package com.espearqsoftware.metadataextractor.domain.entity;

import jakarta.persistence.*;
import lombok.*;
import java.time.LocalDateTime;

@Entity
@Table(name = "file_processing_logs")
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

    @Column(nullable = false, length = 50)
    private String stage;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private ProcessingStatus status;

    @Column(name = "created_at", nullable = false)
    private LocalDateTime createdAt;

    @Column(name = "completed_at")
    private LocalDateTime completedAt;

    @Column(name = "processing_time_ms")
    private Long processingTimeMs;

    @Column(name = "message", columnDefinition = "TEXT")
    private String message;

    @Column(name = "error_details", columnDefinition = "TEXT")
    private String errorDetails;

    @Column(name = "retry_count")
    @Builder.Default
    private Integer retryCount = 0;

    public enum ProcessingStatus {
        PENDING, IN_PROGRESS, SUCCESS, FAILED, RETRYING
    }

    @PrePersist
    protected void onCreate() {
        if (createdAt == null) {
            createdAt = LocalDateTime.now();
        }
    }

    public void markAsCompleted() {
        this.completedAt = LocalDateTime.now();
        this.status = ProcessingStatus.SUCCESS;
        if (this.createdAt != null) {
            this.processingTimeMs = java.time.Duration.between(this.createdAt, this.completedAt).toMillis();
        }
    }

    public void markAsCompleted(String message) {
        markAsCompleted();
        this.message = message;
    }

    public void markAsFailed(String errorMessage, String stackTrace) {
        this.completedAt = LocalDateTime.now();
        this.status = ProcessingStatus.FAILED;
        this.message = errorMessage != null && errorMessage.length() > 500 ? errorMessage.substring(0, 500) : errorMessage;
        this.errorDetails = stackTrace != null && stackTrace.length() > 2000 ? stackTrace.substring(0, 2000) : stackTrace;
        if (this.createdAt != null) {
            this.processingTimeMs = java.time.Duration.between(this.createdAt, this.completedAt).toMillis();
        }
    }

    public void incrementRetry() {
        this.retryCount++;
        this.status = ProcessingStatus.RETRYING;
    }
}
