package com.espearqsoftware.encryptor.domain.entity;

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

    @Column(name = "file_data", columnDefinition = "bytea")
    private byte[] fileData;

    @Column(length = 64)
    private String hash;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private FileStatus status;

    @Column(name = "current_pipeline_stage", length = 50)
    private String currentPipelineStage;

    @Column(name = "processing_started_at")
    private LocalDateTime processingStartedAt;

    @Column(name = "encrypted_aes_key", length = 512)
    private String encryptedAesKey;

    public void markAsProcessing(String stage) {
        this.status = FileStatus.PROCESSING;
        this.currentPipelineStage = stage;
        if (this.processingStartedAt == null) {
            this.processingStartedAt = LocalDateTime.now();
        }
    }

    public enum FileStatus {
        PENDING, PROCESSING, COMPLETED, FAILED
    }
}
