package com.espearqsoftware.metadataextractor.infrastructure.persistence.jpa;

import com.espearqsoftware.metadataextractor.domain.entity.FileProcessingLog;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;
import java.util.List;

@Repository
public interface FileProcessingLogRepository extends JpaRepository<FileProcessingLog, Long> {
    
    List<FileProcessingLog> findByFileIdOrderByCreatedAtDesc(String fileId);

    List<FileProcessingLog> findByFileIdAndStage(String fileId, String stage);

    @Query("SELECT AVG(fpl.processingTimeMs) FROM FileProcessingLog fpl WHERE fpl.stage = :stage AND fpl.status = 'SUCCESS'")
    Double findAverageProcessingTimeByStage(String stage);

    @Query("SELECT COUNT(fpl) FROM FileProcessingLog fpl WHERE fpl.stage = :stage AND fpl.status = 'FAILED'")
    Long countFailuresByStage(String stage);
}
