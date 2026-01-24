package com.espearqsoftware.hashgenerator.application.service;

import com.espearqsoftware.hashgenerator.application.dto.FileProcessingMessage;
import com.espearqsoftware.hashgenerator.domain.entity.FileEntity;
import com.espearqsoftware.hashgenerator.domain.entity.FileProcessingLog;
import com.espearqsoftware.hashgenerator.infrastructure.persistence.FileRepository;
import com.espearqsoftware.hashgenerator.infrastructure.persistence.FileProcessingLogRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.security.MessageDigest;

@Service
@RequiredArgsConstructor
@Slf4j
public class HashGenerationService {

    private final FileRepository fileRepository;
    private final FileProcessingLogRepository processingLogRepository;

    @Transactional
    public String generateAndSaveHash(FileProcessingMessage message) {
        long startTime = System.currentTimeMillis();
        
        FileProcessingLog processingLog = FileProcessingLog.builder()
                .fileId(message.getFileId())
                .stage("HASH_GENERATION")
                .status(FileProcessingLog.ProcessingStatus.IN_PROGRESS)
                .retryCount(message.getRetryCount() != null ? message.getRetryCount() : 0)
                .build();
        processingLog = processingLogRepository.save(processingLog);

        try {
            // Fetch file
            FileEntity file = fileRepository.findById(message.getFileId())
                    .orElseThrow(() -> new RuntimeException("File not found: " + message.getFileId()));

            // Update status
            file.markAsProcessing("HASH_GENERATION");
            fileRepository.save(file);

            // Generate SHA-256
            String hash = calculateSHA256(file.getFileData());

            // Update file with hash
            file.setHash(hash);
            fileRepository.save(file);

            // Mark success
            long time = System.currentTimeMillis() - startTime;
            processingLog.markAsCompleted("Hash generated: " + hash.substring(0, 16) + "...");
            processingLog.setProcessingTimeMs(time);
            processingLogRepository.save(processingLog);

            log.info("Hash generation successful: fileId={}, hash={}, time={}ms", 
                    message.getFileId(), hash.substring(0, 16), time);

            return hash;

        } catch (Exception e) {
            long time = System.currentTimeMillis() - startTime;
            processingLog.markAsFailed(e.getMessage(), getStackTrace(e));
            processingLog.setProcessingTimeMs(time);
            processingLogRepository.save(processingLog);

            log.error("Hash generation failed: fileId={}, error={}", message.getFileId(), e.getMessage());
            throw new RuntimeException("Hash generation failed", e);
        }
    }

    private String calculateSHA256(byte[] data) throws Exception {
        MessageDigest digest = MessageDigest.getInstance("SHA-256");
        byte[] hash = digest.digest(data);
        return bytesToHex(hash);
    }

    private String bytesToHex(byte[] bytes) {
        StringBuilder result = new StringBuilder();
        for (byte b : bytes) {
            result.append(String.format("%02x", b));
        }
        return result.toString();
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
