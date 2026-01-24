package com.espearqsoftware.coreapi.infrastructure.persistence.repository;

import com.espearqsoftware.coreapi.domain.entity.FileProcessingLog;
import com.espearqsoftware.coreapi.domain.entity.FileProcessingLog.ProcessingStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface FileProcessingLogRepository extends JpaRepository<FileProcessingLog, String> {

    // ============ Find Methods ============

    List<FileProcessingLog> findByFileIdOrderByCreatedAtDesc(String fileId);

    List<FileProcessingLog> findByFileIdAndStage(String fileId, String stage);

    Optional<FileProcessingLog> findFirstByFileIdAndStageOrderByCreatedAtDesc(String fileId, String stage);

    List<FileProcessingLog> findByStatus(ProcessingStatus status);

    @Query("SELECT f FROM FileProcessingLog f WHERE f.fileId = :fileId AND f.status = :status ORDER BY f.createdAt DESC")
    List<FileProcessingLog> findByFileIdAndStatus(@Param("fileId") String fileId, @Param("status") ProcessingStatus status);

    // ============ Statistics ============

    @Query("SELECT COUNT(f) FROM FileProcessingLog f WHERE f.fileId = :fileId AND f.status = 'FAILED'")
    long countFailedAttempts(@Param("fileId") String fileId);

    @Query("SELECT AVG(f.processingTimeMs) FROM FileProcessingLog f WHERE f.stage = :stage AND f.status = 'SUCCESS'")
    Double getAverageProcessingTimeByStage(@Param("stage") String stage);
}
