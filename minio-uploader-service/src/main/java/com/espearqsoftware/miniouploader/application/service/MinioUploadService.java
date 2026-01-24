package com.espearqsoftware.miniouploader.application.service;

import com.espearqsoftware.miniouploader.application.dto.FileProcessingMessage;
import com.espearqsoftware.miniouploader.domain.entity.FileEntity;
import com.espearqsoftware.miniouploader.domain.entity.FileProcessingLog;
import com.espearqsoftware.miniouploader.infrastructure.config.MinioConfig;
import com.espearqsoftware.miniouploader.infrastructure.persistence.FileRepository;
import com.espearqsoftware.miniouploader.infrastructure.persistence.FileProcessingLogRepository;
import io.minio.BucketExistsArgs;
import io.minio.MakeBucketArgs;
import io.minio.MinioClient;
import io.minio.PutObjectArgs;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.io.ByteArrayInputStream;

@Service
@RequiredArgsConstructor
@Slf4j
public class MinioUploadService {

    private final FileRepository fileRepository;
    private final FileProcessingLogRepository processingLogRepository;
    private final MinioClient minioClient;
    private final MinioConfig minioConfig;

    @Transactional
    public void uploadFiles(FileProcessingMessage message) {
        long startTime = System.currentTimeMillis();

        FileProcessingLog processingLog = FileProcessingLog.builder()
                .fileId(message.getFileId())
                .stage("STORAGE")
                .status(FileProcessingLog.ProcessingStatus.IN_PROGRESS)
                .retryCount(message.getRetryCount() != null ? message.getRetryCount() : 0)
                .build();
        processingLog = processingLogRepository.save(processingLog);

        try {
            // Fetch file
            FileEntity file = fileRepository.findById(message.getFileId())
                    .orElseThrow(() -> new RuntimeException("File not found: " + message.getFileId()));

            // Update status
            file.markAsProcessing("STORAGE");
            fileRepository.save(file);

            // Ensure buckets exist
            ensureBucketExists(minioConfig.getOriginalBucket());
            ensureBucketExists(minioConfig.getEncryptedBucket());

            // Upload original file
            String originalPath = String.format("%s/%s", file.getUserId(), file.getId());
            minioClient.putObject(PutObjectArgs.builder()
                    .bucket(minioConfig.getOriginalBucket())
                    .object(originalPath)
                    .stream(new ByteArrayInputStream(file.getFileData()), file.getFileData().length, -1)
                    .contentType(file.getContentType())
                    .build());

            String originalUrl = String.format("%s/%s/%s", 
                    minioConfig.getEndpoint(), minioConfig.getOriginalBucket(), originalPath);

            // Upload encrypted file
            String encryptedPath = String.format("%s/%s-encrypted", file.getUserId(), file.getId());
            minioClient.putObject(PutObjectArgs.builder()
                    .bucket(minioConfig.getEncryptedBucket())
                    .object(encryptedPath)
                    .stream(new ByteArrayInputStream(message.getEncryptedFileData()), 
                            message.getEncryptedFileData().length, -1)
                    .contentType(file.getContentType())
                    .build());

            String encryptedUrl = String.format("%s/%s/%s", 
                    minioConfig.getEndpoint(), minioConfig.getEncryptedBucket(), encryptedPath);

            // Update file with URLs and mark as completed
            file.markCompletedWithUrls(originalUrl, encryptedUrl);
            
            // Clear file_data to save space (now in MinIO)
            // file.setFileData(null); // COMMENTED: file_data has NOT NULL constraint
            fileRepository.save(file);

            // Mark success
            long time = System.currentTimeMillis() - startTime;
            processingLog.markAsCompleted(String.format("Files uploaded to MinIO. Original: %s, Encrypted: %s", 
                    originalUrl, encryptedUrl));
            processingLog.setProcessingTimeMs(time);
            processingLogRepository.save(processingLog);

            log.info("Upload successful: fileId={}, time={}ms, original={}, encrypted={}", 
                    message.getFileId(), time, originalUrl, encryptedUrl);

        } catch (Exception e) {
            long time = System.currentTimeMillis() - startTime;
            processingLog.markAsFailed(e.getMessage(), getStackTrace(e));
            processingLog.setProcessingTimeMs(time);
            processingLogRepository.save(processingLog);

            log.error("Upload failed: fileId={}, error={}", message.getFileId(), e.getMessage());
            throw new RuntimeException("MinIO upload failed", e);
        }
    }

    private void ensureBucketExists(String bucketName) {
        try {
            boolean exists = minioClient.bucketExists(BucketExistsArgs.builder()
                    .bucket(bucketName)
                    .build());
            
            if (!exists) {
                minioClient.makeBucket(MakeBucketArgs.builder()
                        .bucket(bucketName)
                        .build());
                log.info("Created bucket: {}", bucketName);
            }
        } catch (Exception e) {
            log.error("Failed to ensure bucket exists: {}", bucketName, e);
            throw new RuntimeException("Bucket creation failed", e);
        }
    }

    private String getStackTrace(Exception e) {
        StringBuilder sb = new StringBuilder();
        sb.append(e.getClass().getName()).append(": ").append(e.getMessage()).append("\n");
        for (StackTraceElement element : e.getStackTrace()) {
            sb.append("\tat ").append(element.toString()).append("\n");
            if (sb.length() > 2000) break;
        }
        return sb.toString();
    }
}
