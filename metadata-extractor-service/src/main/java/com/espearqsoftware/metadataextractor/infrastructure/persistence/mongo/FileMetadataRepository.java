package com.espearqsoftware.metadataextractor.infrastructure.persistence.mongo;

import com.espearqsoftware.metadataextractor.domain.entity.FileMetadata;
import org.springframework.data.mongodb.repository.MongoRepository;
import org.springframework.stereotype.Repository;
import java.util.Optional;

@Repository
public interface FileMetadataRepository extends MongoRepository<FileMetadata, String> {
    Optional<FileMetadata> findByFileId(String fileId);
    boolean existsByFileId(String fileId);
}
