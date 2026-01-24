package com.espearqsoftware.soapservice.domain.repository;

import com.espearqsoftware.soapservice.domain.entity.FileMetadata;
import org.springframework.data.mongodb.repository.MongoRepository;
import org.springframework.stereotype.Repository;
import java.util.Optional;

@Repository
public interface FileMetadataRepository extends MongoRepository<FileMetadata, String> {

    Optional<FileMetadata> findByFileId(String fileId);

    boolean existsByFileId(String fileId);
}
