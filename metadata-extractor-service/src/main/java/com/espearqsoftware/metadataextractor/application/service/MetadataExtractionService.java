package com.espearqsoftware.metadataextractor.application.service;

import com.espearqsoftware.metadataextractor.application.dto.FileProcessingMessage;
import com.espearqsoftware.metadataextractor.domain.entity.FileEntity;
import com.espearqsoftware.metadataextractor.domain.entity.FileMetadata;
import com.espearqsoftware.metadataextractor.domain.entity.FileProcessingLog;
import com.espearqsoftware.metadataextractor.infrastructure.persistence.jpa.FileRepository;
import com.espearqsoftware.metadataextractor.infrastructure.persistence.jpa.FileProcessingLogRepository;
import com.espearqsoftware.metadataextractor.infrastructure.persistence.mongo.FileMetadataRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.apache.tika.metadata.Metadata;
import org.apache.tika.parser.AutoDetectParser;
import org.apache.tika.parser.ParseContext;
import org.apache.tika.sax.BodyContentHandler;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.io.ByteArrayInputStream;
import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.Map;

@Service
@RequiredArgsConstructor
@Slf4j
public class MetadataExtractionService {

    private final FileRepository fileRepository;
    private final FileMetadataRepository fileMetadataRepository;
    private final FileProcessingLogRepository processingLogRepository;

    @Transactional
    public void extractAndSaveMetadata(FileProcessingMessage message) {
        long startTime = System.currentTimeMillis();
        
        FileProcessingLog processingLog = FileProcessingLog.builder()
                .fileId(message.getFileId())
                .stage("METADATA_EXTRACTION")
                .status(FileProcessingLog.ProcessingStatus.IN_PROGRESS)
                .retryCount(message.getRetryCount() != null ? message.getRetryCount() : 0)
                .build();
        processingLog = processingLogRepository.save(processingLog);

        try {
            // Fetch file from PostgreSQL
            FileEntity fileEntity = fileRepository.findById(message.getFileId())
                    .orElseThrow(() -> new RuntimeException("File not found: " + message.getFileId()));

            // Update file status
            fileEntity.markAsProcessing("METADATA_EXTRACTION");
            fileRepository.save(fileEntity);

            // Extract metadata using Apache Tika
            Map<String, Object> extractedMetadata = extractMetadata(
                    fileEntity.getFileData(), 
                    fileEntity.getContentType()
            );

            // Build FileMetadata document
            FileMetadata fileMetadata = buildFileMetadata(fileEntity, extractedMetadata);

            // Save to MongoDB
            fileMetadataRepository.save(fileMetadata);

            // Mark processing log as success
            long time = System.currentTimeMillis() - startTime;
            int fieldCount = extractedMetadata != null ? extractedMetadata.size() : 0;
            String successMessage = String.format("Extracted %d metadata fields", fieldCount);
            processingLog.markAsCompleted(successMessage);
            processingLog.setProcessingTimeMs(time);
            processingLogRepository.save(processingLog);

            log.info("Metadata extraction successful: fileId={}", message.getFileId());

        } catch (Exception e) {
            long time = System.currentTimeMillis() - startTime;
            processingLog.markAsFailed(e.getMessage(), getStackTrace(e));
            processingLog.setProcessingTimeMs(time);
            processingLogRepository.save(processingLog);

            log.error("Metadata extraction failed: fileId={}, error={}", 
                    message.getFileId(), e.getMessage());
            throw new RuntimeException("Failed to extract metadata", e);
        }
    }

    private Map<String, Object> extractMetadata(byte[] fileData, String contentType) {
        Map<String, Object> result = new HashMap<>();

        try {
            BodyContentHandler handler = new BodyContentHandler(-1); // No limit
            Metadata metadata = new Metadata();
            ParseContext context = new ParseContext();
            AutoDetectParser parser = new AutoDetectParser();

            ByteArrayInputStream inputStream = new ByteArrayInputStream(fileData);
            parser.parse(inputStream, handler, metadata, context);

            // Extract all metadata
            for (String name : metadata.names()) {
                result.put(name, metadata.get(name));
            }

            // Special handling for documents
            if (contentType.contains("pdf") || contentType.contains("word") || contentType.contains("document")) {
                result.put("pageCount", metadata.get("xmpTPg:NPages"));
                result.put("author", metadata.get("meta:author"));
                result.put("title", metadata.get("dc:title"));
                result.put("creationDate", metadata.get("meta:creation-date"));
                result.put("producer", metadata.get("pdf:producer"));
            }

            // Special handling for images
            if (contentType.contains("image")) {
                result.put("width", metadata.get("tiff:ImageWidth"));
                result.put("height", metadata.get("tiff:ImageLength"));
                result.put("cameraModel", metadata.get("Model"));
                result.put("dateTimeTaken", metadata.get("EXIF DateTimeOriginal"));
            }

            log.debug("Extracted {} metadata fields", result.size());

        } catch (Exception e) {
            log.warn("Error extracting detailed metadata: {}", e.getMessage());
        }

        return result;
    }

    private FileMetadata buildFileMetadata(FileEntity fileEntity, Map<String, Object> extracted) {
        FileMetadata.FileMetadataBuilder builder = FileMetadata.builder()
                .fileId(fileEntity.getId())
                .filename(fileEntity.getFilename())
                .contentType(fileEntity.getContentType())
                .size(fileEntity.getSize())
                .userId(fileEntity.getUserId())
                .processedAt(LocalDateTime.now())
                .additionalMetadata(extracted);

        // Build document metadata if applicable
        if (fileEntity.getContentType().contains("pdf") || 
            fileEntity.getContentType().contains("word") ||
            fileEntity.getContentType().contains("document")) {
            
            builder.documentMetadata(FileMetadata.DocumentMetadata.builder()
                    .author(getString(extracted, "author"))
                    .title(getString(extracted, "title"))
                    .pageCount(getInteger(extracted, "pageCount"))
                    .creationDate(getLocalDateTime(extracted, "creationDate"))
                    .subject(getString(extracted, "subject"))
                    .build());
        }

        // Build image metadata if applicable
        if (fileEntity.getContentType().contains("image")) {
            builder.imageMetadata(FileMetadata.ImageMetadata.builder()
                    .width(getInteger(extracted, "width"))
                    .height(getInteger(extracted, "height"))
                    .cameraModel(getString(extracted, "cameraModel"))
                    .cameraManufacturer(getString(extracted, "cameraManufacturer"))
                    .captureDate(getLocalDateTime(extracted, "captureDate"))
                    .build());
        }

        return builder.build();
    }

    private String getString(Map<String, Object> map, String key) {
        Object value = map.get(key);
        return value != null ? value.toString() : null;
    }

    private Integer getInteger(Map<String, Object> map, String key) {
        Object value = map.get(key);
        if (value == null) return null;
        try {
            return Integer.parseInt(value.toString());
        } catch (NumberFormatException e) {
            return null;
        }
    }

    private LocalDateTime getLocalDateTime(Map<String, Object> map, String key) {
        Object value = map.get(key);
        if (value == null) return null;
        if (value instanceof LocalDateTime) {
            return (LocalDateTime) value;
        }
        return null;
    }

    private String getStackTrace(Exception e) {
        StringBuilder sb = new StringBuilder();
        sb.append(e.getClass().getName()).append(": ").append(e.getMessage()).append("\n");
        for (StackTraceElement element : e.getStackTrace()) {
            sb.append("\tat ").append(element.toString()).append("\n");
            if (sb.length() > 2000) break; // Limit size
        }
        return sb.toString();
    }
}
