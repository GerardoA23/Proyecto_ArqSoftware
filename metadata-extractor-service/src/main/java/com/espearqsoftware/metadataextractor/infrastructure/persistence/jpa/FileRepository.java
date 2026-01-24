package com.espearqsoftware.metadataextractor.infrastructure.persistence.jpa;

import com.espearqsoftware.metadataextractor.domain.entity.FileEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;
import java.util.Optional;

@Repository
public interface FileRepository extends JpaRepository<FileEntity, String> {
    Optional<FileEntity> findByHash(String hash);
    boolean existsByHash(String hash);
}
