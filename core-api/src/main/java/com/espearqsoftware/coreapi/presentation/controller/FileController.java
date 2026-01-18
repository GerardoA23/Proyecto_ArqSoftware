package com.espearqsoftware.coreapi.presentation.controller;

import com.espearqsoftware.coreapi.application.dto.FileMetadataDTO;
import com.espearqsoftware.coreapi.application.service.FileStorageService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.core.io.InputStreamResource;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.io.InputStream;
import java.util.List;

@RestController
@RequestMapping("/files")
@RequiredArgsConstructor
@Slf4j
public class FileController {

    private final FileStorageService fileStorageService;

    @PostMapping(consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<FileMetadataDTO> uploadFile(
            @RequestParam("file") MultipartFile file,
            @RequestParam(value = "uploadedBy", defaultValue = "anonymous") String uploadedBy) {
        log.info("REST request to upload file: {}", file.getOriginalFilename());
        FileMetadataDTO response = fileStorageService.uploadFile(file, uploadedBy);
        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }

    @GetMapping("/{id}/metadata")
    public ResponseEntity<FileMetadataDTO> getFileMetadata(@PathVariable String id) {
        log.info("REST request to get file metadata by ID: {}", id);
        FileMetadataDTO response = fileStorageService.getFileMetadata(id);
        return ResponseEntity.ok(response);
    }

    @GetMapping("/{id}/download")
    public ResponseEntity<InputStreamResource> downloadFile(@PathVariable String id) {
        log.info("REST request to download file with ID: {}", id);
        FileMetadataDTO metadata = fileStorageService.getFileMetadata(id);
        InputStream inputStream = fileStorageService.downloadFile(id);

        if (inputStream == null) {
            return ResponseEntity.notFound().build();
        }

        HttpHeaders headers = new HttpHeaders();
        headers.add(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"" + metadata.getOriginalFileName() + "\"");
        headers.add(HttpHeaders.CONTENT_TYPE, metadata.getContentType());

        return ResponseEntity.ok()
                .headers(headers)
                .body(new InputStreamResource(inputStream));
    }

    @GetMapping
    public ResponseEntity<List<FileMetadataDTO>> getAllFiles() {
        log.info("REST request to get all files");
        List<FileMetadataDTO> response = fileStorageService.getAllFiles();
        return ResponseEntity.ok(response);
    }

    @GetMapping("/user/{username}")
    public ResponseEntity<List<FileMetadataDTO>> getFilesByUser(@PathVariable String username) {
        log.info("REST request to get files for user: {}", username);
        List<FileMetadataDTO> response = fileStorageService.getFilesByUser(username);
        return ResponseEntity.ok(response);
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> deleteFile(@PathVariable String id) {
        log.info("REST request to delete file with ID: {}", id);
        fileStorageService.deleteFile(id);
        return ResponseEntity.noContent().build();
    }
}
