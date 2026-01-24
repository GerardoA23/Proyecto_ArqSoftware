package com.espearqsoftware.encryptor.application.service;

import com.espearqsoftware.encryptor.application.dto.FileProcessingMessage;
import com.espearqsoftware.encryptor.domain.entity.FileEntity;
import com.espearqsoftware.encryptor.domain.entity.FileProcessingLog;
import com.espearqsoftware.encryptor.infrastructure.persistence.FileRepository;
import com.espearqsoftware.encryptor.infrastructure.persistence.FileProcessingLogRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import javax.crypto.Cipher;
import javax.crypto.KeyGenerator;
import javax.crypto.SecretKey;
import javax.crypto.spec.GCMParameterSpec;
import java.nio.ByteBuffer;
import java.security.KeyPair;
import java.security.SecureRandom;
import java.util.Base64;

@Service
@RequiredArgsConstructor
@Slf4j
public class EncryptionService {

    private final FileRepository fileRepository;
    private final FileProcessingLogRepository processingLogRepository;
    private final KeyPair rsaKeyPair;

    private static final int GCM_IV_LENGTH = 12;
    private static final int GCM_TAG_LENGTH = 128;

    @Transactional
    public byte[] encryptFile(FileProcessingMessage message) {
        long startTime = System.currentTimeMillis();

        FileProcessingLog processingLog = FileProcessingLog.builder()
                .fileId(message.getFileId())
                .stage("ENCRYPTION")
                .status(FileProcessingLog.ProcessingStatus.IN_PROGRESS)
                .retryCount(message.getRetryCount() != null ? message.getRetryCount() : 0)
                .build();
        processingLog = processingLogRepository.save(processingLog);

        try {
            // Fetch file
            FileEntity file = fileRepository.findById(message.getFileId())
                    .orElseThrow(() -> new RuntimeException("File not found: " + message.getFileId()));

            // Update status
            file.markAsProcessing("ENCRYPTION");
            fileRepository.save(file);

            // Generate AES key
            KeyGenerator keyGen = KeyGenerator.getInstance("AES");
            keyGen.init(256);
            SecretKey aesKey = keyGen.generateKey();

            // Encrypt file with AES-GCM
            byte[] iv = new byte[GCM_IV_LENGTH];
            SecureRandom random = new SecureRandom();
            random.nextBytes(iv);

            Cipher cipher = Cipher.getInstance("AES/GCM/NoPadding");
            GCMParameterSpec spec = new GCMParameterSpec(GCM_TAG_LENGTH, iv);
            cipher.init(Cipher.ENCRYPT_MODE, aesKey, spec);

            byte[] encryptedData = cipher.doFinal(file.getFileData());

            // Combine IV + encrypted data
            byte[] encryptedFile = ByteBuffer.allocate(iv.length + encryptedData.length)
                    .put(iv)
                    .put(encryptedData)
                    .array();

            // Encrypt AES key with RSA
            Cipher rsaCipher = Cipher.getInstance("RSA/ECB/OAEPWITHSHA-256ANDMGF1PADDING");
            rsaCipher.init(Cipher.ENCRYPT_MODE, rsaKeyPair.getPublic());
            byte[] encryptedAesKey = rsaCipher.doFinal(aesKey.getEncoded());
            String encryptedAesKeyBase64 = Base64.getEncoder().encodeToString(encryptedAesKey);

            // Save encrypted key
            file.setEncryptedAesKey(encryptedAesKeyBase64);
            fileRepository.save(file);

            // Mark success
            long time = System.currentTimeMillis() - startTime;
            processingLog.markAsCompleted("File encrypted successfully");
            processingLog.setProcessingTimeMs(time);
            processingLogRepository.save(processingLog);

            log.info("Encryption successful: fileId={}, size={}KB, time={}ms",
                    message.getFileId(), encryptedFile.length / 1024, time);

            return encryptedFile;

        } catch (Exception e) {
            long time = System.currentTimeMillis() - startTime;
            processingLog.markAsFailed(e.getMessage(), getStackTrace(e));
            processingLog.setProcessingTimeMs(time);
            processingLogRepository.save(processingLog);

            log.error("Encryption failed: fileId={}, error={}", message.getFileId(), e.getMessage());
            throw new RuntimeException("Encryption failed", e);
        }
    }

    private String getStackTrace(Exception e) {
        StringBuilder sb = new StringBuilder();
        sb.append(e.getClass().getName()).append(": ").append(e.getMessage()).append("\n");
        for (StackTraceElement element : e.getStackTrace()) {
            sb.append("\tat ").append(element.toString()).append("\n");
            if (sb.length() > 2000) break;
        }
        return sb.toString();
    }
}
