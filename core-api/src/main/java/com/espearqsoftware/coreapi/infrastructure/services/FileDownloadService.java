package com.espearqsoftware.coreapi.infrastructure.services;

import com.espearqsoftware.coreapi.domain.entity.FileMetadata;
import com.espearqsoftware.coreapi.domain.repository.FileMetadataRepository;
import io.minio.GetObjectArgs;
import io.minio.MinioClient;
import io.minio.errors.MinioException;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.io.InputStream;

@Service
@RequiredArgsConstructor
public class FileDownloadService {

    private final FileMetadataRepository fileMetadataRepository;
    private final MinioClient minioClient;

    @Value("${minio.bucket-name}")
    private String bucketName;

    public FileMetadata getFileMetadata(String id) {
        return fileMetadataRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("File not found with id: " + id));
    }

    public InputStream downloadFile(String objectName) {
        try {
            return minioClient.getObject(
                    GetObjectArgs.builder()
                            .bucket(bucketName)
                            .object(objectName)
                            .build());
        } catch (MinioException e) {
            throw new RuntimeException("Error downloading file from MinIO: " + e.getMessage());
        } catch (Exception e) {
            throw new RuntimeException("An unexpected error occurred during file download: " + e.getMessage());
        }
    }
}
