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

    @NotBlank(message = "Filename is required")
    @Size(max = 255, message = "Filename max 255 characters")
    private String filename;

    @NotBlank(message = "Content type is required")
    @Size(max = 100, message = "Content type max 100 characters")
    private String contentType;

    @NotNull(message = "File data is required")
    private String fileDataBase64;

    @Size(max = 500, message = "Description max 500 characters")
    private String description;

    @Size(max = 500, message = "Tags max 500 characters")
    private String tags;
}
