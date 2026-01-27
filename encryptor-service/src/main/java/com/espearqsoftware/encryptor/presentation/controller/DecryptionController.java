package com.espearqsoftware.encryptor.presentation.controller;

import com.espearqsoftware.encryptor.application.dto.DecryptRequest;
import com.espearqsoftware.encryptor.application.dto.FileProcessingMessage;
import com.espearqsoftware.encryptor.application.service.EncryptionService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDateTime;
import java.util.Base64;

@RestController
@RequestMapping("/api/decrypt")
@RequiredArgsConstructor
@Slf4j
@CrossOrigin(origins = "*")
public class DecryptionController {

    private final EncryptionService encryptionService;

    /**
     * Endpoint REST para desencriptar archivo de forma síncrona
     */
    @PostMapping
    public ResponseEntity<byte[]> decryptFile(@RequestBody DecryptRequest request) {
        try {
            log.info("Decryption request received: fileId={}", request.getFileId());
            
            // Decodificar datos encriptados desde Base64
            byte[] encryptedFileData = Base64.getDecoder().decode(request.getEncryptedFileDataBase64());
            
            // Crear mensaje para el servicio
            FileProcessingMessage message = FileProcessingMessage.builder()
                    .fileId(request.getFileId())
                    .userId(request.getUserId())
                    .filename(request.getFilename())
                    .contentType(request.getContentType())
                    .encryptedFileData(encryptedFileData)
                    .encryptedAesKey(request.getEncryptedAesKey())
                    .stage("DECRYPTION")
                    .timestamp(LocalDateTime.now())
                    .build();
            
            // Desencriptar
            byte[] decryptedData = encryptionService.decryptFile(message);
            
            log.info("File decrypted successfully: fileId={}, size={} bytes", 
                    request.getFileId(), decryptedData.length);
            
            // Retornar archivo desencriptado
            HttpHeaders headers = new HttpHeaders();
            headers.setContentType(MediaType.APPLICATION_OCTET_STREAM);
            headers.setContentLength(decryptedData.length);
            
            return ResponseEntity.ok()
                    .headers(headers)
                    .body(decryptedData);
                    
        } catch (Exception e) {
            log.error("Error decrypting file: fileId={}, error={}", 
                    request.getFileId(), e.getMessage(), e);
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .body(null);
        }
    }
}
