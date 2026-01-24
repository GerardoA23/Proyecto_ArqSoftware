package com.espearqsoftware.coreapi.application.service;

import com.espearqsoftware.coreapi.application.dto.file.FileEventMessage;
import com.espearqsoftware.coreapi.application.dto.file.FileListResponse;
import com.espearqsoftware.coreapi.application.dto.file.FileUploadRequest;
import com.espearqsoftware.coreapi.application.dto.file.FileUploadResponse;
import com.espearqsoftware.coreapi.domain.constants.FileConstants;
import com.espearqsoftware.coreapi.domain.entity.FileEntity;
import com.espearqsoftware.coreapi.domain.entity.FileStatus;
import com.espearqsoftware.coreapi.domain.exception.FileSizeLimitExceededException;
import com.espearqsoftware.coreapi.domain.exception.FileNotFoundException;
import com.espearqsoftware.coreapi.domain.exception.InvalidFileException;
import com.espearqsoftware.coreapi.infrastructure.config.RabbitMQConfig;
import com.espearqsoftware.coreapi.infrastructure.persistence.repository.FileRepository;
import io.github.resilience4j.circuitbreaker.annotation.CircuitBreaker;
import io.github.resilience4j.retry.annotation.Retry;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Base64;
import java.util.List;
import java.util.UUID;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
@Slf4j
public class FileService {

    private final FileRepository fileRepository;
    private final RabbitTemplate rabbitTemplate;

    // ============ Public Methods ============

    @Transactional
    @CircuitBreaker(name = "fileUpload", fallbackMethod = "uploadFileFallback")
    @Retry(name = "fileUpload")
    public FileUploadResponse uploadFile(FileUploadRequest request, String userId) {
        log.info("Uploading file: filename={}, userId={}", request.getFilename(), userId);

        // Validate file
        validateFileRequest(request);

        // Decode base64 file data
        byte[] fileData = decodeBase64(request.getFileDataBase64());

        // Validate file size
        validateFileSize(fileData.length);

        // Calculate hash
        String hash = calculateHash(fileData);

        // Check for duplicate
        if (fileRepository.existsByHash(hash)) {
            log.warn("Duplicate file detected: hash={}", hash);
        }

        // Create and save file entity
        FileEntity file = FileEntity.builder()
                .id(UUID.randomUUID().toString())
                .filename(request.getFilename())
                .contentType(request.getContentType())
                .size((long) fileData.length)
                .userId(userId)
                .fileData(fileData)
                .hash(hash)
                .status(FileStatus.PENDING) // Changed to PENDING to start pipeline
                .description(request.getDescription())
                .tags(request.getTags())
                .uploadDate(LocalDateTime.now())
                .currentPipelineStage("UPLOADED")
                .build();

        FileEntity saved = fileRepository.save(file);

        // Publish event to RabbitMQ to start pipeline
        publishFileToPipeline(saved);

        log.info("File uploaded successfully: fileId={}, size={} bytes, pipeline started", 
                saved.getId(), saved.getSize());

        return mapToUploadResponse(saved);
    }

    @Transactional(readOnly = true)
    @CircuitBreaker(name = "fileQuery", fallbackMethod = "getFileByIdFallback")
    @Retry(name = "fileQuery")
    public FileEntity getFileById(String fileId) {
        log.info("Fetching file: fileId={}", fileId);
        return fileRepository.findById(fileId)
                .orElseThrow(() -> new FileNotFoundException(fileId));
    }

    @Transactional(readOnly = true)
    @CircuitBreaker(name = "fileQuery", fallbackMethod = "findByUserFallback")
    public Page<FileEntity> findByUser(String userId, Pageable pageable) {
        log.info("Fetching files for user: userId={}, page={}", userId, pageable.getPageNumber());
        return fileRepository.findByUserId(userId, pageable);
    }

    @Transactional(readOnly = true)
    public List<FileListResponse> getAllUserFiles(String userId) {
        log.info("Fetching all files for user: userId={}", userId);
        List<FileEntity> files = fileRepository.findAllByUserOrderByUploadDateDesc(userId);
        return files.stream()
                .map(this::mapToListResponse)
                .collect(Collectors.toList());
    }

    @Transactional(readOnly = true)
    public long getUserFileCount(String userId) {
        return fileRepository.countByUserId(userId);
    }

    @Transactional(readOnly = true)
    public long getUserTotalFileSize(String userId) {
        return fileRepository.sumFileSizeByUserId(userId);
    }

    @Transactional
    public void deleteFile(String fileId, String userId) {
        log.info("Deleting file: fileId={}, userId={}", fileId, userId);

        if (!fileRepository.existsByIdAndUserId(fileId, userId)) {
            throw new FileNotFoundException(fileId);
        }

        fileRepository.deleteById(fileId);
        log.info("File deleted successfully: fileId={}", fileId);
    }

    // ============ Private Methods ============

    private void validateFileRequest(FileUploadRequest request) {
        if (request.getFilename() == null || request.getFilename().trim().isEmpty()) {
            throw new InvalidFileException(FileConstants.INVALID_FILENAME_MESSAGE);
        }

        if (request.getFileDataBase64() == null || request.getFileDataBase64().trim().isEmpty()) {
            throw new InvalidFileException(FileConstants.FILE_EMPTY_MESSAGE);
        }
    }

    private byte[] decodeBase64(String base64Data) {
        try {
            return Base64.getDecoder().decode(base64Data);
        } catch (IllegalArgumentException e) {
            log.error("Invalid base64 data: {}", e.getMessage());
            throw new InvalidFileException(FileConstants.INVALID_BASE64_MESSAGE, e);
        }
    }

    private void validateFileSize(long size) {
        if (size < FileConstants.MIN_FILE_SIZE) {
            throw new InvalidFileException(FileConstants.FILE_EMPTY_MESSAGE);
        }

        if (size > FileConstants.MAX_FILE_SIZE) {
            throw new FileSizeLimitExceededException(size, FileConstants.MAX_FILE_SIZE);
        }
    }

    private String calculateHash(byte[] data) {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            byte[] hash = digest.digest(data);
            StringBuilder hexString = new StringBuilder();
            for (byte b : hash) {
                String hex = Integer.toHexString(0xff & b);
                if (hex.length() == 1) {
                    hexString.append('0');
                }
                hexString.append(hex);
            }
            return hexString.toString();
        } catch (NoSuchAlgorithmException e) {
            log.error("SHA-256 algorithm not found", e);
            return UUID.randomUUID().toString();
        }
    }

    /**
     * Publishes file to pipeline for processing.
     * This is the new pipeline flow starting at METADATA_EXTRACTION stage.
     */
    private void publishFileToPipeline(FileEntity file) {
        // Use FileProcessingMessage DTO for pipeline
        com.espearqsoftware.coreapi.application.dto.pipeline.FileProcessingMessage message = 
            com.espearqsoftware.coreapi.application.dto.pipeline.FileProcessingMessage.builder()
                .fileId(file.getId())
                .userId(file.getUserId())
                .filename(file.getFilename())
                .contentType(file.getContentType())
                .size(file.getSize())
                .stage("METADATA_EXTRACTION")
                .retryCount(0)
                .timestamp(LocalDateTime.now())
                .build();

        rabbitTemplate.convertAndSend(
                RabbitMQConfig.FILE_EXCHANGE,
                RabbitMQConfig.FILE_PROCESSING_ROUTING_KEY,
                message
        );

        log.info("Published file to pipeline: fileId={}, stage=METADATA_EXTRACTION", file.getId());
    }
    
    /**
     * Legacy method kept for backward compatibility with notifications.
     * This method will be used by the final pipeline stage to notify clients.
     * @deprecated Kept for future notification flow after pipeline completion
     */
    @Deprecated
    @SuppressWarnings("unused")
    private void publishFileUploadedEvent(FileEntity file) {
        FileEventMessage message = FileEventMessage.builder()
                .fileId(file.getId())
                .filename(file.getFilename())
                .userId(file.getUserId())
                .status(file.getStatus().name())
                .size(file.getSize())
                .timestamp(LocalDateTime.now())
                .eventType("UPLOADED")
                .build();

        rabbitTemplate.convertAndSend(
                RabbitMQConfig.FILE_EXCHANGE,
                RabbitMQConfig.FILE_NOTIFICATIONS_ROUTING_KEY,
                message
        );

        log.info("Published file uploaded notification: fileId={}", file.getId());
    }

    private FileUploadResponse mapToUploadResponse(FileEntity file) {
        return FileUploadResponse.builder()
                .fileId(file.getId())
                .filename(file.getFilename())
                .contentType(file.getContentType())
                .size(file.getSize())
                .status(file.getStatus().name())
                .uploadDate(file.getUploadDate())
                .userId(file.getUserId())
                .hash(file.getHash())
                .build();
    }

    private FileListResponse mapToListResponse(FileEntity file) {
        DateTimeFormatter formatter = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");
        return FileListResponse.builder()
                .fileId(file.getId())
                .filename(file.getFilename())
                .contentType(file.getContentType())
                .size(file.getSize())
                .status(file.getStatus().name())
                .uploadDate(file.getUploadDate().format(formatter))
                .description(file.getDescription())
                .build();
    }

    // ============ Circuit Breaker Fallback Methods ============

    @SuppressWarnings("unused") // Used by Resilience4j at runtime
    private FileUploadResponse uploadFileFallback(FileUploadRequest request, String userId, Exception ex) {
        log.error("Circuit breaker activated for uploadFile. Fallback method called. Error: {}", ex.getMessage());
        
        return FileUploadResponse.builder()
                .fileId(UUID.randomUUID().toString())
                .filename(request.getFilename())
                .contentType(request.getContentType())
                .size(0L)
                .status("ERROR")
                .uploadDate(LocalDateTime.now())
                .userId(userId)
                .hash("fallback")
                .build();
    }

    @SuppressWarnings("unused") // Used by Resilience4j at runtime
    private FileEntity getFileByIdFallback(String fileId, Exception ex) {
        log.error("Circuit breaker activated for getFileById. Fallback method called. Error: {}", ex.getMessage());
        
        return FileEntity.builder()
                .id(fileId)
                .filename("Service Unavailable")
                .contentType("text/plain")
                .size(0L)
                .status(FileStatus.FAILED)
                .uploadDate(LocalDateTime.now())
                .userId("system")
                .hash("fallback")
                .build();
    }

    @SuppressWarnings("unused") // Used by Resilience4j at runtime
    private Page<FileEntity> findByUserFallback(String userId, Pageable pageable, Exception ex) {
        log.error("Circuit breaker activated for findByUser. Fallback method called. Error: {}", ex.getMessage());
        return Page.empty();
    }
}
