package com.espearqsoftware.coreapi.application.service;

import com.espearqsoftware.coreapi.application.dto.file.FileEventMessage;
import com.espearqsoftware.coreapi.application.dto.file.FileListResponse;
import com.espearqsoftware.coreapi.application.dto.file.FileUploadRequest;
import com.espearqsoftware.coreapi.application.dto.file.FileUploadResponse;
import com.espearqsoftware.coreapi.application.dto.pipeline.FileProcessingMessage;
import com.espearqsoftware.coreapi.domain.constants.FileConstants;
import com.espearqsoftware.coreapi.domain.entity.FileEntity;
import com.espearqsoftware.coreapi.domain.entity.FileStatus;
import com.espearqsoftware.coreapi.domain.exception.FileSizeLimitExceededException;
import com.espearqsoftware.coreapi.domain.exception.FileNotFoundException;
import com.espearqsoftware.coreapi.domain.exception.InvalidFileException;
import com.espearqsoftware.coreapi.infrastructure.config.RabbitMQConfig;
import com.espearqsoftware.coreapi.infrastructure.persistence.repository.FileRepository;
import io.github.resilience4j.circuitbreaker.annotation.CircuitBreaker;
import io.github.resilience4j.retry.annotation.Retry;
import io.minio.GetObjectArgs;
import io.minio.MinioClient;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.client.RestTemplate;

import java.io.InputStream;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Base64;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
@Slf4j
public class FileService {

    private final FileRepository fileRepository;
    private final RabbitTemplate rabbitTemplate;
    private final MinioClient minioClient;
    private final RestTemplate restTemplate;

    @Value("${minio.bucket-name}")
    private String minioBucketName;

    @Value("${encryptor.service.url}")
    private String encryptorServiceUrl;

    @Transactional
    @CircuitBreaker(name = "fileUpload", fallbackMethod = "uploadFileFallback")
    @Retry(name = "fileUpload")
    public FileUploadResponse uploadFile(FileUploadRequest request, String userId) {
        log.info("Actualizando archivo: filename={}, userId={}", request.getFilename(), userId);

        validateFileRequest(request);
        byte[] fileData = decodeBase64(request.getFileDataBase64());
        validateFileSize(fileData.length);
        String hash = calculateHash(fileData);

        if (fileRepository.existsByHash(hash)) {
            log.warn("Archivo duplicado detectado: hash={}", hash);
        }

        FileEntity file = FileEntity.builder()
                .id(UUID.randomUUID().toString())
                .filename(request.getFilename())
                .contentType(request.getContentType())
                .size((long) fileData.length)
                .userId(userId)
                .fileData(fileData)
                .hash(hash)
                .status(FileStatus.COMPLETED)
                .description(request.getDescription())
                .tags(request.getTags())
                .uploadDate(LocalDateTime.now())
                .currentPipelineStage("COMPLETED")
                .build();

        FileEntity saved = fileRepository.save(file);
        publishFileToPipeline(saved);

        log.info("Archivo subido exitosamente: fileId={}, tamaño={} bytes, pipeline iniciado", 
                saved.getId(), saved.getSize());

        return mapToUploadResponse(saved);
    }

    @Transactional(readOnly = true)
    @CircuitBreaker(name = "fileQuery", fallbackMethod = "getFileByIdFallback")
    @Retry(name = "fileQuery")
    public FileEntity getFileById(String fileId) {
        log.info("Obteniendo archivo: fileId={}", fileId);
        return fileRepository.findById(fileId)
                .orElseThrow(() -> new FileNotFoundException(fileId));
    }

    @Transactional(readOnly = true)
    @CircuitBreaker(name = "fileQuery", fallbackMethod = "findByUserFallback")
    public Page<FileEntity> findByUser(String userId, Pageable pageable) {
        log.info("Obteniendo archivos para usuario: userId={}, página={}", userId, pageable.getPageNumber());
        return fileRepository.findByUserId(userId, pageable);
    }

    @Transactional(readOnly = true)
    public List<FileListResponse> getAllUserFiles(String userId) {
        log.info("Obteniendo todos los archivos para usuario: userId={}", userId);
        List<FileEntity> files = fileRepository.findAllByUserOrderByUploadDateDesc(userId);
        return files.stream()
                .map(this::mapToListResponse)
                .collect(Collectors.toList());
    }

    @Transactional(readOnly = true)
    public long getUserFileCount(String userId) {
        return fileRepository.countByUserId(userId);
    }

    @Transactional(readOnly = true)
    public long getUserTotalFileSize(String userId) {
        return fileRepository.sumFileSizeByUserId(userId);
    }

    @Transactional(readOnly = true)
    public Map<String, Object> getUserFileStats(String userId) {
        log.info("Obteniendo estadísticas de archivos para usuario: {}", userId);

        Map<String, Object> stats = new HashMap<>();
        
        // Totales
        long totalFiles = fileRepository.countByUserId(userId);
        long totalSize = fileRepository.sumFileSizeByUserId(userId);
        
        stats.put("totalFiles", totalFiles);
        stats.put("totalSize", totalSize);
        
        // Archivos recientes (últimos 7 días)
        LocalDateTime weekAgo = LocalDateTime.now().minusDays(7);
        long recentUploads = fileRepository.findAllByUserOrderByUploadDateDesc(userId).stream()
                .filter(f -> f.getUploadDate() != null && f.getUploadDate().isAfter(weekAgo))
                .count();
        stats.put("recentUploads", recentUploads);
        
        // Por estado
        Map<String, Long> byStatus = new HashMap<>();
        List<Object[]> statusCounts = fileRepository.countByUserIdGroupByStatus(userId);
        for (Object[] row : statusCounts) {
            FileStatus status = (FileStatus) row[0];
            Long count = (Long) row[1];
            byStatus.put(status.name().toLowerCase(), count);
        }
        stats.put("byStatus", byStatus);
        
        // Por tipo MIME
        Map<String, Long> byMimeType = new HashMap<>();
        List<Object[]> mimeTypeCounts = fileRepository.countByUserIdGroupByContentType(userId);
        for (Object[] row : mimeTypeCounts) {
            String mimeType = (String) row[0];
            Long count = (Long) row[1];
            byMimeType.put(mimeType != null ? mimeType : "unknown", count);
        }
        stats.put("byMimeType", byMimeType);
        
        // Por categoría
        Map<String, Long> byCategory = new HashMap<>();
        for (Object[] row : mimeTypeCounts) {
            String mimeType = (String) row[0];
            Long count = (Long) row[1];
            String category = getCategoryFromMimeType(mimeType);
            byCategory.merge(category, count, Long::sum);
        }
        stats.put("byCategory", byCategory);
        
        log.info("Estadísticas para usuario {}: {} archivos, {} bytes", userId, totalFiles, totalSize);
        
        return stats;
    }
    
    private String getCategoryFromMimeType(String mimeType) {
        if (mimeType == null || mimeType.isEmpty()) {
            return "Otros";
        }
        
        if (mimeType.startsWith("image/")) {
            return "Imágenes";
        } else if (mimeType.startsWith("video/")) {
            return "Videos";
        } else if (mimeType.startsWith("audio/")) {
            return "Audio";
        } else if (mimeType.contains("pdf")) {
            return "PDF";
        } else if (mimeType.contains("word") || mimeType.contains("document")) {
            return "Documentos";
        } else if (mimeType.contains("excel") || mimeType.contains("spreadsheet")) {
            return "Hojas de Cálculo";
        } else if (mimeType.contains("zip") || mimeType.contains("rar") || mimeType.contains("compressed")) {
            return "Archivos Comprimidos";
        } else if (mimeType.startsWith("text/")) {
            return "Texto";
        } else {
            return "Otros";
        }
    }

    @Transactional
    public void deleteFile(String fileId, String userId) {
        log.info("Deleting file: fileId={}, userId={}", fileId, userId);

        FileEntity file = fileRepository.findById(fileId)
            .orElseThrow(() -> new FileNotFoundException(fileId));

        log.info("Deleting file owned by userId: {}, requested by: {}", file.getUserId(), userId);

        fileRepository.deleteById(fileId);
        log.info("File deleted successfully: fileId={}", fileId);
    }

    /**
     * Copiar un archivo compartido al espacio del usuario actual
     */
    @Transactional
    public FileEntity copyFileToUser(String sourceFileId, String targetUserId) {
        log.info("Copiando archivo compartido al usuario: sourceFileId={}, targetUserId={}", sourceFileId, targetUserId);
        
        FileEntity sourceFile = fileRepository.findById(sourceFileId)
            .orElseThrow(() -> new FileNotFoundException(sourceFileId));
        
        FileEntity copiedFile = FileEntity.builder()
                .id(UUID.randomUUID().toString())
                .filename(sourceFile.getFilename())
                .contentType(sourceFile.getContentType())
                .size(sourceFile.getSize())
                .userId(targetUserId)
                .fileData(sourceFile.getFileData())
                .hash(sourceFile.getHash())
                .status(sourceFile.getStatus())
                .description(sourceFile.getDescription())
                .tags(sourceFile.getTags())
                .uploadDate(LocalDateTime.now())
                .currentPipelineStage(sourceFile.getCurrentPipelineStage())
                .encryptedUrl(sourceFile.getEncryptedUrl())
                .build();
        
        FileEntity savedCopy = fileRepository.save(copiedFile);
        
        log.info("Archivo copiado exitosamente: newFileId={}, filename={}, targetUserId={}", 
                savedCopy.getId(), savedCopy.getFilename(), targetUserId);
        
        return savedCopy;
    }

    @Transactional
    public int markPendingFilesAsAvailable() {
        
        List<FileEntity> pendingFiles = fileRepository.findByStatus(FileStatus.PENDING);
        int count = 0;
        
        for (FileEntity file : pendingFiles) {
            file.setStatus(FileStatus.COMPLETED);
            fileRepository.save(file);
            count++;
        }
        
        return count;
    }

    /**
     * Descargar y desencriptar archivo desde MinIO
     */
    @Transactional(readOnly = true)
    public byte[] downloadAndDecryptFile(String fileId) {
        log.info("Descargando y desencriptando archivo desde MinIO: fileId={}", fileId);
        
        try {
            FileEntity file = getFileById(fileId);
            
            if (file.getEncryptedUrl() == null || file.getEncryptedUrl().isEmpty()) {
                log.error("El archivo no tiene versión encriptada en MinIO: fileId={}", fileId);
                throw new InvalidFileException("El archivo no tiene versión encriptada en MinIO: " + fileId);
            }
            
            // Extraer bucket y path del archivo encriptado desde la URL
            String[] bucketAndPath = extractBucketAndPathFromMinioUrl(file.getEncryptedUrl());
            String bucket = bucketAndPath[0];
            String encryptedPath = bucketAndPath[1];
            
            log.info("Descargando archivo encriptado desde MinIO: bucket={}, path={}", bucket, encryptedPath);
            
            // Descargar archivo encriptado desde MinIO
            byte[] encryptedData;
            try (InputStream stream = minioClient.getObject(
                    GetObjectArgs.builder()
                        .bucket(bucket)
                        .object(encryptedPath)
                        .build())) {
                encryptedData = stream.readAllBytes();
            }
            
            log.info("Archivo encriptado descargado desde MinIO: size={} bytes", encryptedData.length);
            
            // Crear mensaje para desencriptación
            FileProcessingMessage message = FileProcessingMessage.builder()
                    .fileId(file.getId())
                    .userId(file.getUserId())
                    .filename(file.getFilename())
                    .contentType(file.getContentType())
                    .encryptedFileData(encryptedData)
                    .encryptedAesKey(file.getEncryptedAesKey())
                    .stage("DECRYPTION")
                    .timestamp(LocalDateTime.now())
                    .build();
            
            // Llamar al encryptor-service para desencriptar
            
            Map<String, Object> requestBody = new HashMap<>();
            requestBody.put("fileId", file.getId());
            requestBody.put("userId", file.getUserId());
            requestBody.put("filename", file.getFilename());
            requestBody.put("contentType", file.getContentType());
            requestBody.put("encryptedFileDataBase64", Base64.getEncoder().encodeToString(encryptedData));
            requestBody.put("encryptedAesKey", file.getEncryptedAesKey());
            
            try {
                String decryptUrl = encryptorServiceUrl + "/api/decrypt";
                log.info("Llamando al endpoint de desencriptación: {}", decryptUrl);
                
                ResponseEntity<byte[]> response = restTemplate.postForEntity(
                        decryptUrl,
                        requestBody,
                        byte[].class
                );
                
                if (response.getStatusCode().is2xxSuccessful() && response.getBody() != null) {
                    log.info("Archivo desencriptado exitosamente: fileId={}, size={} bytes", 
                            fileId, response.getBody().length);
                    return response.getBody();
                } else {
                    log.error("El servicio de desencriptación devolvió un error: status={}", response.getStatusCode());
                    throw new RuntimeException("El servicio de desencriptación devolvió un error: " + response.getStatusCode());
                }
                
            } catch (Exception e) {
                log.error("Error llamando al servicio de desencriptación: {}", e.getMessage(), e);
                log.warn("Recurriendo a file_data de la base de datos");
                
                // Fallback: usar archivo original de BD
                if (file.getFileData() == null || file.getFileData().length == 0) {
                    log.error("La data del archivo no está disponible como respaldo: fileId={}", fileId);
                    throw new InvalidFileException("La data del archivo no está disponible como respaldo: " + fileId);
                }
                
                return file.getFileData();
            }
            
        } catch (Exception e) {
            log.error("Error descargando y desencriptando archivo: fileId={}, error={}", fileId, e.getMessage(), e);
            throw new RuntimeException("Error al descargar y desencriptar archivo: " + e.getMessage(), e);
        }
    }
    
    /**
     * Extrae el bucket y path del objeto MinIO desde la URL completa
     */
    private String[] extractBucketAndPathFromMinioUrl(String url) {
        try {
            int bucketStart = url.indexOf("/", url.indexOf("://") + 3);
            int pathStart = url.indexOf("/", bucketStart + 1);
            
            String bucket = url.substring(bucketStart + 1, pathStart);
            String path = url.substring(pathStart + 1);
            
            return new String[]{bucket, path};
        } catch (Exception e) {
            log.error("Error extrayendo bucket y path desde URL de MinIO: {}", url, e);
            throw new InvalidFileException("Formato de URL de MinIO inválido: " + url);
        }
    }

    private void validateFileRequest(FileUploadRequest request) {
        if (request.getFilename() == null || request.getFilename().trim().isEmpty()) {
            throw new InvalidFileException(FileConstants.INVALID_FILENAME_MESSAGE);
        }

        if (request.getFileDataBase64() == null || request.getFileDataBase64().trim().isEmpty()) {
            throw new InvalidFileException(FileConstants.FILE_EMPTY_MESSAGE);
        }
    }

    private byte[] decodeBase64(String base64Data) {
        try {
            return Base64.getDecoder().decode(base64Data);
        } catch (IllegalArgumentException e) {
            log.error("Datos base64 inválidos: {}", e.getMessage());
            throw new InvalidFileException(FileConstants.INVALID_BASE64_MESSAGE, e);
        }
    }

    private void validateFileSize(long size) {
        if (size < FileConstants.MIN_FILE_SIZE) {
            throw new InvalidFileException(FileConstants.FILE_EMPTY_MESSAGE);
        }

        if (size > FileConstants.MAX_FILE_SIZE) {
            throw new FileSizeLimitExceededException(size, FileConstants.MAX_FILE_SIZE);
        }
    }

    private String calculateHash(byte[] data) {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            byte[] hash = digest.digest(data);
            StringBuilder hexString = new StringBuilder();
            for (byte b : hash) {
                String hex = Integer.toHexString(0xff & b);
                if (hex.length() == 1) {
                    hexString.append('0');
                }
                hexString.append(hex);
            }
            return hexString.toString();
        } catch (NoSuchAlgorithmException e) {
            log.error("Algoritmo SHA-256 no encontrado", e);
            return UUID.randomUUID().toString();
        }
    }

    /**
     * Publica el archivo en la pipeline para su procesamiento.
     */
    private void publishFileToPipeline(FileEntity file) {
        com.espearqsoftware.coreapi.application.dto.pipeline.FileProcessingMessage message = 
            com.espearqsoftware.coreapi.application.dto.pipeline.FileProcessingMessage.builder()
                .fileId(file.getId())
                .userId(file.getUserId())
                .filename(file.getFilename())
                .contentType(file.getContentType())
                .size(file.getSize())
                .stage("METADATA_EXTRACTION")
                .retryCount(0)
                .timestamp(LocalDateTime.now())
                .build();

        rabbitTemplate.convertAndSend(
                RabbitMQConfig.FILE_EXCHANGE,
                RabbitMQConfig.FILE_PROCESSING_ROUTING_KEY,
                message
        );

        log.info("Published file to pipeline: fileId={}, stage=METADATA_EXTRACTION", file.getId());
    }
    
    /**
     * Método legado mantenido para compatibilidad con notificaciones.
     */
    @Deprecated
    @SuppressWarnings("unused")
    private void publishFileUploadedEvent(FileEntity file) {
        FileEventMessage message = FileEventMessage.builder()
                .fileId(file.getId())
                .filename(file.getFilename())
                .userId(file.getUserId())
                .status(file.getStatus().name())
                .size(file.getSize())
                .timestamp(LocalDateTime.now())
                .eventType("UPLOADED")
                .build();

        rabbitTemplate.convertAndSend(
                RabbitMQConfig.FILE_EXCHANGE,
                RabbitMQConfig.FILE_NOTIFICATIONS_ROUTING_KEY,
                message
        );
    }

    private FileUploadResponse mapToUploadResponse(FileEntity file) {
        return FileUploadResponse.builder()
                .fileId(file.getId())
                .filename(file.getFilename())
                .contentType(file.getContentType())
                .size(file.getSize())
                .status(file.getStatus().name())
                .uploadDate(file.getUploadDate())
                .userId(file.getUserId())
                .hash(file.getHash())
                .build();
    }

    private FileListResponse mapToListResponse(FileEntity file) {
        DateTimeFormatter formatter = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");
        return FileListResponse.builder()
                .fileId(file.getId())
                .filename(file.getFilename())
                .contentType(file.getContentType())
                .size(file.getSize())
                .status(file.getStatus().name())
                .uploadDate(file.getUploadDate().format(formatter))
                .description(file.getDescription())
                .hash(file.getHash())
                .build();
    }

    @SuppressWarnings("unused")
    private FileUploadResponse uploadFileFallback(FileUploadRequest request, String userId, Exception ex) {
        log.error("Error: {}", ex.getMessage());
        
        return FileUploadResponse.builder()
                .fileId(UUID.randomUUID().toString())
                .filename(request.getFilename())
                .contentType(request.getContentType())
                .size(0L)
                .status("ERROR")
                .uploadDate(LocalDateTime.now())
                .userId(userId)
                .hash("fallback")
                .build();
    }

    @SuppressWarnings("unused")
    private FileEntity getFileByIdFallback(String fileId, Exception ex) {
        log.error("Error: {}", ex.getMessage());
        
        return FileEntity.builder()
                .id(fileId)
                .filename("Service Unavailable")
                .contentType("text/plain")
                .size(0L)
                .status(FileStatus.FAILED)
                .uploadDate(LocalDateTime.now())
                .userId("system")
                .hash("fallback")
                .build();
    }

    @SuppressWarnings("unused")
    private Page<FileEntity> findByUserFallback(String userId, Pageable pageable, Exception ex) {
        log.error("Error: {}", ex.getMessage());
        return Page.empty();
    }
}
