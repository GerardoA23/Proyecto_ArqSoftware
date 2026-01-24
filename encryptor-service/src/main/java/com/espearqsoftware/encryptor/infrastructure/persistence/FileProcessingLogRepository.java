package com.espearqsoftware.encryptor.infrastructure.persistence;

import com.espearqsoftware.encryptor.domain.entity.FileProcessingLog;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface FileProcessingLogRepository extends JpaRepository<FileProcessingLog, String> {
}
