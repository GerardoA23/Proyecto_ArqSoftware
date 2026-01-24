package com.espearqsoftware.soapservice.application.service;

import com.espearqsoftware.soapservice.domain.entity.FileEntity;
import com.espearqsoftware.soapservice.domain.entity.FileMetadata;
import com.espearqsoftware.soapservice.domain.entity.FileProcessingLog;
import com.espearqsoftware.soapservice.domain.repository.FileMetadataRepository;
import com.espearqsoftware.soapservice.domain.repository.FileProcessingLogRepository;
import com.espearqsoftware.soapservice.domain.repository.FileRepository;
import io.github.resilience4j.circuitbreaker.annotation.CircuitBreaker;
import io.github.resilience4j.retry.annotation.Retry;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import javax.xml.datatype.DatatypeFactory;
import javax.xml.datatype.XMLGregorianCalendar;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.GregorianCalendar;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Collections;

@Service
@RequiredArgsConstructor
@Slf4j
public class FileBusinessService {

    private final FileRepository fileRepository;
    private final FileMetadataRepository fileMetadataRepository;
    private final FileProcessingLogRepository fileProcessingLogRepository;

    // ============ getFileInfo ============

    @Transactional(readOnly = true)
    @CircuitBreaker(name = "soapService", fallbackMethod = "getFileInfoFallback")
    @Retry(name = "soapService")
    public Map<String, Object> getFileInfo(String fileId) {
        log.info("Getting file info: fileId={}", fileId);

        FileEntity file = fileRepository.findById(fileId)
            .orElseThrow(() -> new IllegalArgumentException("File not found: " + fileId));

        Map<String, Object> fileInfo = new HashMap<>();
        fileInfo.put("fileId", file.getId());
        fileInfo.put("filename", file.getFilename());
        fileInfo.put("contentType", file.getContentType());
        fileInfo.put("size", file.getSize());
        fileInfo.put("uploadDate", toXMLGregorianCalendar(file.getUploadDate()));
        fileInfo.put("userId", file.getUserId());
        fileInfo.put("hash", file.getHash());
        fileInfo.put("status", file.getStatus());
        fileInfo.put("tags", file.getTags());

        // MongoDB metadata
        FileMetadata metadata = fileMetadataRepository.findByFileId(fileId).orElse(null);
        if (metadata != null && metadata.getExtractedMetadata() != null) {
            fileInfo.put("metadata", metadata.getExtractedMetadata());
        } else {
            fileInfo.put("metadata", new HashMap<>());
        }

        log.info("File info retrieved: fileId={}", fileId);
        return fileInfo;
    }

    // ============ listFiles ============

    @Transactional(readOnly = true)
    @CircuitBreaker(name = "soapService", fallbackMethod = "listFilesFallback")
    @Retry(name = "soapService")
    public Map<String, Object> listFiles(String userId, int page, int size) {
        log.info("Listing files: userId={}, page={}, size={}", userId, page, size);

        Pageable pageable = PageRequest.of(page, size);
        Page<FileEntity> filesPage = fileRepository.findByUserId(userId, pageable);

        Map<String, Object> response = new HashMap<>();
        response.put("files", filesPage.getContent());
        response.put("totalElements", filesPage.getTotalElements());
        response.put("totalPages", filesPage.getTotalPages());
        response.put("currentPage", page);

        log.info("Listed {} files for userId={}", filesPage.getNumberOfElements(), userId);
        return response;
    }

    // ============ getFilesByStatus ============
@CircuitBreaker(name = "soapService", fallbackMethod = "getFilesByStatusFallback")
    @Retry(name = "soapService")
    
    @Transactional(readOnly = true)
    public List<FileEntity> getFilesByStatus(String status) {
        log.info("Getting files by status: status={}", status);

        List<FileEntity> files = fileRepository.findByStatus(status);

        log.info("Found {} files with status={}", files.size(), status);
        return files;
    }

    // ============ getProcessingStats ============
@CircuitBreaker(name = "soapService", fallbackMethod = "getProcessingStatsFallback")
    @Retry(name = "soapService")
    
    @Transactional(readOnly = true)
    public Map<String, Object> getProcessingStats() {
        log.info("Getting processing stats");

        long totalFiles = fileRepository.count();
        long pendingFiles = fileRepository.countByStatus("PENDING");
        long processingFiles = fileRepository.countByStatus("PROCESSING");
        long completedFiles = fileRepository.countByStatus("COMPLETED");
        long errorFiles = fileProcessingLogRepository.countErrors();
        
        Double avgFileSize = fileRepository.averageFileSize();
        Double avgProcessingTime = fileProcessingLogRepository.averageProcessingTime();

        Map<String, Object> stats = new HashMap<>();
        stats.put("totalFiles", totalFiles);
        stats.put("pendingFiles", pendingFiles);
        stats.put("processingFiles", processingFiles);
        stats.put("completedFiles", completedFiles);
        stats.put("errorFiles", errorFiles);
        stats.put("averageFileSize", avgFileSize != null ? avgFileSize : 0.0);
        stats.put("averageProcessingTimeMs", avgProcessingTime != null ? avgProcessingTime : 0.0);

        log.info("Processing stats retrieved: totalFiles={}, completedFiles={}", totalFiles, completedFiles);
        return stats;
    }

    // ============ getFileProcessingHistory ============
@CircuitBreaker(name = "soapService", fallbackMethod = "getFileProcessingHistoryFallback")
    @Retry(name = "soapService")
    
    @Transactional(readOnly = true)
    public Map<String, Object> getFileProcessingHistory(String fileId) {
        log.info("Getting processing history: fileId={}", fileId);

        if (!fileRepository.existsById(fileId)) {
            throw new IllegalArgumentException("File not found: " + fileId);
        }

        List<FileProcessingLog> logs = fileProcessingLogRepository.findByFileIdOrderByCreatedAtAsc(fileId);

        Map<String, Object> history = new HashMap<>();
        history.put("fileId", fileId);
        history.put("totalSteps", logs.size());
        history.put("steps", logs);

        log.info("Processing history retrieved: fileId={}, steps={}", fileId, logs.size());
        return history;
    }

    // ============ Private Utilities ============

    private XMLGregorianCalendar toXMLGregorianCalendar(LocalDateTime dateTime) {
        if (dateTime == null) {
            return null;
        }
        try {
            GregorianCalendar calendar = GregorianCalendar.from(dateTime.atZone(ZoneId.systemDefault()));
            return DatatypeFactory.newInstance().newXMLGregorianCalendar(calendar);
        } catch (Exception e) {
            log.error("Error converting LocalDateTime to XMLGregorianCalendar", e);
            return null;
        }
    }

    // ============ Circuit Breaker Fallback Methods ============

    private Map<String, Object> getFileInfoFallback(String fileId, Exception ex) {
        log.error("Circuit breaker activated for getFileInfo. Fallback method called. Error: {}", ex.getMessage());
        
        Map<String, Object> fallbackInfo = new HashMap<>();
        fallbackInfo.put("fileId", fileId);
        fallbackInfo.put("filename", "Service Unavailable");
        fallbackInfo.put("status", "ERROR");
        fallbackInfo.put("error", "Service temporarily unavailable");
        return fallbackInfo;
    }

    private Map<String, Object> listFilesFallback(String userId, int page, int size, Exception ex) {
        log.error("Circuit breaker activated for listFiles. Fallback method called. Error: {}", ex.getMessage());
        
        Map<String, Object> fallbackResponse = new HashMap<>();
        fallbackResponse.put("files", Collections.emptyList());
        fallbackResponse.put("totalElements", 0L);
        fallbackResponse.put("totalPages", 0);
        fallbackResponse.put("currentPage", page);
        fallbackResponse.put("error", "Service temporarily unavailable");
        return fallbackResponse;
    }

    private List<FileEntity> getFilesByStatusFallback(String status, Exception ex) {
        log.error("Circuit breaker activated for getFilesByStatus. Fallback method called. Error: {}", ex.getMessage());
        return Collections.emptyList();
    }

    private Map<String, Object> getProcessingStatsFallback(Exception ex) {
        log.error("Circuit breaker activated for getProcessingStats. Fallback method called. Error: {}", ex.getMessage());
        
        Map<String, Object> fallbackStats = new HashMap<>();
        fallbackStats.put("totalFiles", 0L);
        fallbackStats.put("pendingFiles", 0L);
        fallbackStats.put("processingFiles", 0L);
        fallbackStats.put("completedFiles", 0L);
        fallbackStats.put("errorFiles", 0L);
        fallbackStats.put("averageFileSize", 0.0);
        fallbackStats.put("averageProcessingTimeMs", 0.0);
        fallbackStats.put("error", "Service temporarily unavailable");
        return fallbackStats;
    }

    private Map<String, Object> getFileProcessingHistoryFallback(String fileId, Exception ex) {
        log.error("Circuit breaker activated for getFileProcessingHistory. Fallback method called. Error: {}", ex.getMessage());
        
        Map<String, Object> fallbackHistory = new HashMap<>();
        fallbackHistory.put("fileId", fileId);
        fallbackHistory.put("totalSteps", 0);
        fallbackHistory.put("steps", Collections.emptyList());
        fallbackHistory.put("error", "Service temporarily unavailable");
        return fallbackHistory;
    }
}
