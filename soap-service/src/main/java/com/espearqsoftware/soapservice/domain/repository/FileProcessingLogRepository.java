package com.espearqsoftware.soapservice.domain.repository;

import com.espearqsoftware.soapservice.domain.entity.FileProcessingLog;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;
import java.util.List;

@Repository
public interface FileProcessingLogRepository extends JpaRepository<FileProcessingLog, Long> {

    List<FileProcessingLog> findByFileIdOrderByCreatedAtAsc(String fileId);

    @Query("SELECT AVG(f.processingTimeMs) FROM FileProcessingLog f WHERE f.status = 'COMPLETED'")
    Double averageProcessingTime();

    @Query("SELECT COUNT(f) FROM FileProcessingLog f WHERE f.status = 'ERROR'")
    long countErrors();
}
