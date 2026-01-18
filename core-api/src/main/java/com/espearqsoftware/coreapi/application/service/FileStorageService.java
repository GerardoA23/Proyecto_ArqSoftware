package com.espearqsoftware.coreapi.application.service;

import com.espearqsoftware.coreapi.application.dto.FileMetadataDTO;
import com.espearqsoftware.coreapi.domain.entity.FileMetadata;
import com.espearqsoftware.coreapi.domain.repository.FileMetadataRepository;
import com.espearqsoftware.coreapi.infrastructure.config.MinioConfig;
import io.minio.*;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.InputStream;
import java.util.List;
import java.util.UUID;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
@Slf4j
public class FileStorageService {

    private final MinioClient minioClient;
    private final MinioConfig minioConfig;
    private final FileMetadataRepository fileMetadataRepository;

    @CacheEvict(value = "files", allEntries = true)
    public FileMetadataDTO uploadFile(MultipartFile file, String uploadedBy) {
        try {
            log.info("Uploading file: {}", file.getOriginalFilename());
            
            String objectName = UUID.randomUUID().toString() + "_" + file.getOriginalFilename();
            
            minioClient.putObject(
                    PutObjectArgs.builder()
                            .bucket(minioConfig.getBucketName())
                            .object(objectName)
                            .stream(file.getInputStream(), file.getSize(), -1)
                            .contentType(file.getContentType())
                            .build()
            );

            String url = String.format("%s/%s/%s", minioConfig.getEndpoint(), minioConfig.getBucketName(), objectName);

            FileMetadata metadata = FileMetadata.builder()
                    .fileName(objectName)
                    .originalFileName(file.getOriginalFilename())
                    .contentType(file.getContentType())
                    .fileSize(file.getSize())
                    .minioObjectName(objectName)
                    .minioUrl(url)
                    .uploadedBy(uploadedBy)
                    .build();

            metadata = fileMetadataRepository.save(metadata);
            log.info("File uploaded successfully with ID: {}", metadata.getId());

            return mapToDTO(metadata);
        } catch (Exception e) {
            log.error("Error uploading file", e);
            throw new RuntimeException("Error uploading file: " + e.getMessage());
        }
    }

    @Cacheable(value = "files", key = "#id")
    public FileMetadataDTO getFileMetadata(String id) {
        log.info("Fetching file metadata by ID: {}", id);
        FileMetadata metadata = fileMetadataRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("File not found with ID: " + id));
        return mapToDTO(metadata);
    }

    public InputStream downloadFile(String id) {
        try {
            log.info("Downloading file with ID: {}", id);
            FileMetadata metadata = fileMetadataRepository.findById(id)
                    .orElseThrow(() -> new RuntimeException("File not found with ID: " + id));

            return minioClient.getObject(
                    GetObjectArgs.builder()
                            .bucket(minioConfig.getBucketName())
                            .object(metadata.getMinioObjectName())
                            .build()
            );
        } catch (Exception e) {
            log.error("Error downloading file", e);
            throw new RuntimeException("Error downloading file: " + e.getMessage());
        }
    }

    @Cacheable(value = "files")
    public List<FileMetadataDTO> getAllFiles() {
        log.info("Fetching all files");
        return fileMetadataRepository.findAll().stream()
                .map(this::mapToDTO)
                .collect(Collectors.toList());
    }

    @Cacheable(value = "files", key = "#username")
    public List<FileMetadataDTO> getFilesByUser(String username) {
        log.info("Fetching files for user: {}", username);
        return fileMetadataRepository.findByUploadedBy(username).stream()
                .map(this::mapToDTO)
                .collect(Collectors.toList());
    }

    @CacheEvict(value = "files", allEntries = true)
    public void deleteFile(String id) {
        try {
            log.info("Deleting file with ID: {}", id);
            FileMetadata metadata = fileMetadataRepository.findById(id)
                    .orElseThrow(() -> new RuntimeException("File not found with ID: " + id));

            minioClient.removeObject(
                    RemoveObjectArgs.builder()
                            .bucket(minioConfig.getBucketName())
                            .object(metadata.getMinioObjectName())
                            .build()
            );

            fileMetadataRepository.deleteById(id);
            log.info("File deleted successfully with ID: {}", id);
        } catch (Exception e) {
            log.error("Error deleting file", e);
            throw new RuntimeException("Error deleting file: " + e.getMessage());
        }
    }

    private FileMetadataDTO mapToDTO(FileMetadata metadata) {
        return FileMetadataDTO.builder()
                .id(metadata.getId())
                .fileName(metadata.getFileName())
                .originalFileName(metadata.getOriginalFileName())
                .contentType(metadata.getContentType())
                .fileSize(metadata.getFileSize())
                .minioUrl(metadata.getMinioUrl())
                .uploadedBy(metadata.getUploadedBy())
                .customMetadata(metadata.getCustomMetadata())
                .createdAt(metadata.getCreatedAt())
                .updatedAt(metadata.getUpdatedAt())
                .build();
    }
}
