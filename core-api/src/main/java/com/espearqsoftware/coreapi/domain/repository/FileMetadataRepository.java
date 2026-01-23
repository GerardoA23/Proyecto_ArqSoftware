package com.espearqsoftware.coreapi.domain.repository;

import com.espearqsoftware.coreapi.domain.entity.FileMetadata;
import org.springframework.data.mongodb.repository.MongoRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface FileMetadataRepository extends MongoRepository<FileMetadata, String> {
    
    Optional<FileMetadata> findById(String id);

    Optional<FileMetadata> findByMinioOriginalObject(String minioOriginalObject);

    Optional<FileMetadata> findByMinioEncryptedObject(String minioEncryptedObject);
    
    List<FileMetadata> findByUploadedBy(String uploadedBy);
    
}
