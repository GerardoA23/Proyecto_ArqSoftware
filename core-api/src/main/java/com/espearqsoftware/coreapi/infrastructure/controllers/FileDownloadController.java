package com.espearqsoftware.coreapi.infrastructure.controllers;

import com.espearqsoftware.coreapi.domain.entity.FileMetadata;
import com.espearqsoftware.coreapi.infrastructure.services.FileDownloadService;
import lombok.RequiredArgsConstructor;
import org.springframework.core.io.InputStreamResource;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.io.InputStream;

@RestController
@RequestMapping("/api/files")
@RequiredArgsConstructor
public class FileDownloadController {

    private final FileDownloadService fileDownloadService;

    @GetMapping("/{id}/download")
    public ResponseEntity<InputStreamResource> downloadFile(@PathVariable String id) {
        FileMetadata metadata = fileDownloadService.getFileMetadata(id);
        InputStream fileStream = fileDownloadService.downloadFile(metadata.getMinioOriginalObjectName());

        HttpHeaders headers = new HttpHeaders();
        headers.add(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"" + metadata.getFileName() + "\"");

        return ResponseEntity.ok()
                .headers(headers)
                .contentType(MediaType.APPLICATION_OCTET_STREAM)
                .body(new InputStreamResource(fileStream));
    }

    @GetMapping("/{id}/encrypted")
    public ResponseEntity<InputStreamResource> downloadEncryptedFile(@PathVariable String id) {
        FileMetadata metadata = fileDownloadService.getFileMetadata(id);
        InputStream fileStream = fileDownloadService.downloadFile(metadata.getMinioEncryptedObjectName());

        HttpHeaders headers = new HttpHeaders();
        headers.add(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"" + metadata.getFileName() + ".enc\"");

        return ResponseEntity.ok()
                .headers(headers)
                .contentType(MediaType.APPLICATION_OCTET_STREAM)
                .body(new InputStreamResource(fileStream));
    }
}
