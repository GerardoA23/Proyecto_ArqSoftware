package com.espearqsoftware.encryptor.application.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class DecryptRequest {
    private String fileId;
    private String userId;
    private String filename;
    private String contentType;
    private String encryptedFileDataBase64;  // Archivo encriptado en Base64
    private String encryptedAesKey;          // Clave AES encriptada en Base64
}
