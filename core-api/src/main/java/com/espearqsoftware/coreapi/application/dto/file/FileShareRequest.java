package com.espearqsoftware.coreapi.application.dto.file;

import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;
import java.util.UUID;

/**
 * Petición DTO para compartir archivos
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class FileShareRequest {

    @NotNull(message = "Se requiere el ID del archivo")
    private UUID fileId;

    @NotEmpty(message = "Se requiere al menos un destinatario")
    private List<String> recipientUsernames;

    private String message;
}
