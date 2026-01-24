package com.espearqsoftware.miniouploader.infrastructure.persistence;

import com.espearqsoftware.miniouploader.domain.entity.FileProcessingLog;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface FileProcessingLogRepository extends JpaRepository<FileProcessingLog, String> {
}
