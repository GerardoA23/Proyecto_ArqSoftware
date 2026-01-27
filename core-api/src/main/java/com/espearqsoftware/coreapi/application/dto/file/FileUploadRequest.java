package com.espearqsoftware.coreapi.application.dto.file;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class FileUploadRequest {

    @NotBlank(message = "Nombre de archivo es obligatorio")
    @Size(max = 255, message = "Nombre de archivo máximo 255 caracteres")
    private String filename;

    @NotBlank(message = "Tipo de contenido es obligatorio")
    @Size(max = 100, message = "Tipo de contenido máximo 100 caracteres")
    private String contentType;

    @NotNull(message = "Los datos del archivo son obligatorios")
    private String fileDataBase64;

    @Size(max = 500, message = "Descripción máximo 500 caracteres")
    private String description;

    @Size(max = 500, message = "Etiquetas máximo 500 caracteres")
    private String tags;
}
