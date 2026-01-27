package com.espearqsoftware.coreapi.presentation.controller;

import com.espearqsoftware.coreapi.application.service.FileService;
import com.espearqsoftware.coreapi.domain.entity.FileEntity;
import com.espearqsoftware.coreapi.domain.exception.FileNotFoundException;
import com.espearqsoftware.coreapi.infrastructure.security.UserContextService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.core.io.ByteArrayResource;
import org.springframework.core.io.Resource;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.nio.charset.StandardCharsets;
import java.net.URLEncoder;
import java.util.HashMap;
import java.util.Map;

/**
 * REST Controller para operaciones de archivos
 */
@RestController
@RequestMapping("/api/files")
@RequiredArgsConstructor
@Slf4j
@Tag(name = "Files REST", description = "REST API para gestión de archivos")
public class FileRestController {

    private final FileService fileService;
    private final UserContextService userContextService;

    @GetMapping("/download/{fileId}")
    @Operation(summary = "Descargar archivo original", description = "Descarga el archivo original")
    public ResponseEntity<Resource> downloadFile(@PathVariable String fileId) {
        try {
            log.info("Download request: fileId={}", fileId);

            String userId = userContextService.getUserId();
            if (userId == null) {
                log.error("User not authenticated");
                return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(null);
            }

            FileEntity file = fileService.getFileById(fileId);

            if (!file.getUserId().equals(userId)) {
                log.error("Access denied: fileId={}, userId={}, file.userId={}", fileId, userId, file.getUserId());
                return ResponseEntity.status(HttpStatus.FORBIDDEN).body(null);
            }

            byte[] fileData;
            
            if (file.getEncryptedUrl() != null && !file.getEncryptedUrl().isEmpty()) {
                log.info("File has encrypted version, retrieving and decrypting from MinIO: fileId={}", fileId);
                fileData = fileService.downloadAndDecryptFile(fileId);
            } else {
                log.info("File has no encrypted version, using original from DB: fileId={}", fileId);
                if (file.getFileData() == null || file.getFileData().length == 0) {
                    log.error("File data is empty: fileId={}", fileId);
                    return ResponseEntity.status(HttpStatus.NOT_FOUND).body(null);
                }
                fileData = file.getFileData();
            }

ByteArrayResource resource = new ByteArrayResource(fileData);

            String encodedFilename = URLEncoder.encode(file.getFilename(), StandardCharsets.UTF_8.toString())
                    .replace("+", "%20");

            HttpHeaders headers = new HttpHeaders();
            headers.add(HttpHeaders.CONTENT_DISPOSITION, 
                    "attachment; filename=\"" + file.getFilename() + "\"; filename*=UTF-8''" + encodedFilename);
            headers.add(HttpHeaders.CONTENT_TYPE, file.getContentType());
            headers.add(HttpHeaders.CONTENT_LENGTH, String.valueOf(fileData.length));
            headers.add(HttpHeaders.CACHE_CONTROL, "no-cache, no-store, must-revalidate");
            headers.add(HttpHeaders.PRAGMA, "no-cache");
            headers.add(HttpHeaders.EXPIRES, "0");

            log.info("File download successful: fileId={}, filename={}, size={} bytes", 
                    fileId, file.getFilename(), fileData.length);

            return ResponseEntity.ok()
                    .headers(headers)
                    .contentLength(fileData.length)
                    .contentType(MediaType.parseMediaType(file.getContentType()))
                    .body(resource);

        } catch (FileNotFoundException e) {
            log.error("File not found: fileId={}", fileId);
            return ResponseEntity.status(HttpStatus.NOT_FOUND).body(null);
        } catch (Exception e) {
            log.error("Error downloading file: fileId={}, error={}", fileId, e.getMessage(), e);
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(null);
        }
    }

    /**
     * Ver archivo
     */
    @GetMapping("/view/{fileId}")
    @Operation(summary = "Ver archivo", description = "Visualiza un archivo en el navegador (inline)")
    public ResponseEntity<Resource> viewFile(@PathVariable String fileId) {
        try {
            log.info("View request: fileId={}", fileId);

            FileEntity file = fileService.getFileById(fileId);

            if (file.getFileData() == null || file.getFileData().length == 0) {
                log.error("File data is empty: fileId={}", fileId);
                return ResponseEntity.status(HttpStatus.NOT_FOUND).body(null);
            }

            ByteArrayResource resource = new ByteArrayResource(file.getFileData());

            HttpHeaders headers = new HttpHeaders();
            headers.add(HttpHeaders.CONTENT_DISPOSITION, "inline; filename=\"" + file.getFilename() + "\"");
            headers.add(HttpHeaders.CONTENT_TYPE, file.getContentType());

            log.info("File view successful: fileId={}, filename={}", fileId, file.getFilename());

            return ResponseEntity.ok()
                    .headers(headers)
                    .contentLength(file.getSize())
                    .contentType(MediaType.parseMediaType(file.getContentType()))
                    .body(resource);

        } catch (FileNotFoundException e) {
            log.error("File not found: fileId={}", fileId);
            return ResponseEntity.status(HttpStatus.NOT_FOUND).body(null);
        } catch (Exception e) {
            log.error("Error viewing file: fileId={}, error={}", fileId, e.getMessage(), e);
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(null);
        }
    }

    /**
     * Obtener información del archivo
     */
    @GetMapping("/{fileId}")
    @Operation(summary = "Obtener información del archivo", description = "Retorna metadata del archivo sin el contenido")
    public ResponseEntity<?> getFileInfo(@PathVariable String fileId) {
        try {
            log.info("Get file info: fileId={}", fileId);
            
            FileEntity file = fileService.getFileById(fileId);
            
            Map<String, Object> fileData = new HashMap<>();
            fileData.put("fileId", file.getId());
            fileData.put("filename", file.getFilename());
            fileData.put("contentType", file.getContentType());
            fileData.put("size", String.valueOf(file.getSize()));
            fileData.put("status", file.getStatus() != null ? file.getStatus().toString() : "");
            fileData.put("uploadDate", file.getUploadDate() != null ? file.getUploadDate().toString() : "");
            fileData.put("description", file.getDescription() != null ? file.getDescription() : "");
            fileData.put("hash", file.getHash() != null ? file.getHash() : "");
            fileData.put("userId", file.getUserId());
            
            Map<String, Object> data = new HashMap<>();
            data.put("file", fileData);
            
            Map<String, Object> response = new HashMap<>();
            response.put("data", data);
            
            return ResponseEntity.ok(response);

        } catch (FileNotFoundException e) {
            log.error("File not found: fileId={}", fileId);
            Map<String, Object> error = new HashMap<>();
            error.put("error", "File not found");
            error.put("fileId", fileId);
            return ResponseEntity.status(HttpStatus.NOT_FOUND).body(error);
        } catch (Exception e) {
            log.error("Error getting file info: fileId={}, error={}", fileId, e.getMessage(), e);
            Map<String, Object> error = new HashMap<>();
            error.put("error", "Internal server error");
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(error);
        }
    }

    /**
     * Eliminar archivo
     */
    @DeleteMapping("/{fileId}")
    @Operation(summary = "Eliminar archivo", description = "Elimina un archivo por su ID")
    public ResponseEntity<?> deleteFile(@PathVariable String fileId) {
        try {
            log.info("Delete request: fileId={}", fileId);
            
            String userId = userContextService.getUserId();
            if (userId == null) {
                log.error("User not authenticated");
                Map<String, Object> error = new HashMap<>();
                error.put("error", "User not authenticated");
                return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(error);
            }
            
            fileService.deleteFile(fileId, userId);
            
            Map<String, Object> response = new HashMap<>();
            response.put("message", "File deleted successfully");
            response.put("fileId", fileId);
            
            log.info("File deleted successfully: fileId={}, userId={}", fileId, userId);
            
            return ResponseEntity.ok(response);

        } catch (FileNotFoundException e) {
            log.error("File not found: fileId={}", fileId);
            Map<String, Object> error = new HashMap<>();
            error.put("error", "File not found");
            error.put("fileId", fileId);
            return ResponseEntity.status(HttpStatus.NOT_FOUND).body(error);
        } catch (Exception e) {
            log.error("Error deleting file: fileId={}, error={}", fileId, e.getMessage(), e);
            Map<String, Object> error = new HashMap<>();
            error.put("error", e.getMessage());
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(error);
        }
    }

    @PostMapping("/mark-processed")
    @Operation(summary = "Marcar archivos como procesados", description = "Marca archivos PENDING como AVAILABLE (solo desarrollo)")
    public ResponseEntity<?> markAsProcessed() {
        try {
            log.info("Marking PENDING files as AVAILABLE");
            
            int updated = fileService.markPendingFilesAsAvailable();
            
            Map<String, Object> response = new HashMap<>();
            response.put("message", "Files marked as processed");
            response.put("count", updated);
            
            log.info("{} files marked as AVAILABLE", updated);
            
            return ResponseEntity.ok(response);

        } catch (Exception e) {
            log.error("Error marking files as processed: {}", e.getMessage(), e);
            Map<String, Object> error = new HashMap<>();
            error.put("error", e.getMessage());
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(error);
        }
    }

    /**
     * Agregar archivo compartido a mis archivos
     * Crea una copia del archivo en el espacio del usuario actual
     */
    @PostMapping("/{fileId}/add-to-my-files")
    @Operation(summary = "Agregar archivo compartido a mis archivos", 
               description = "Crea una copia de un archivo compartido en el espacio del usuario actual")
    public ResponseEntity<?> addSharedFileToMyFiles(@PathVariable String fileId) {
        try {
            log.info("Request to add shared file to my files: fileId={}", fileId);
            
            String userId = userContextService.getUserId();
            if (userId == null) {
                log.error("User not authenticated");
                Map<String, Object> error = new HashMap<>();
                error.put("error", "User not authenticated");
                return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(error);
            }
            
            FileEntity copiedFile = fileService.copyFileToUser(fileId, userId);
            
            Map<String, Object> fileData = new HashMap<>();
            fileData.put("fileId", copiedFile.getId());
            fileData.put("filename", copiedFile.getFilename());
            fileData.put("contentType", copiedFile.getContentType());
            fileData.put("size", copiedFile.getSize());
            fileData.put("status", copiedFile.getStatus() != null ? copiedFile.getStatus().toString() : "");
            fileData.put("uploadDate", copiedFile.getUploadDate() != null ? copiedFile.getUploadDate().toString() : "");
            fileData.put("userId", copiedFile.getUserId());
            
            Map<String, Object> data = new HashMap<>();
            data.put("file", fileData);
            
            Map<String, Object> response = new HashMap<>();
            response.put("data", data);
            response.put("message", "File added to your files successfully");
            
            log.info("File added to user's files: fileId={}, newFileId={}, userId={}", 
                    fileId, copiedFile.getId(), userId);
            
            return ResponseEntity.ok(response);

        } catch (FileNotFoundException e) {
            log.error("Shared file not found: fileId={}", fileId);
            Map<String, Object> error = new HashMap<>();
            error.put("error", "Shared file not found");
            error.put("fileId", fileId);
            return ResponseEntity.status(HttpStatus.NOT_FOUND).body(error);
        } catch (Exception e) {
            log.error("Error adding shared file to my files: fileId={}, error={}", fileId, e.getMessage(), e);
            Map<String, Object> error = new HashMap<>();
            error.put("error", e.getMessage());
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(error);
        }
    }
}
