package com.espearqsoftware.coreapi.application.dto.auth;

import jakarta.validation.constraints.NotBlank;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * Petición de inicio de sesión DTO
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class LoginRequest {

    @NotBlank(message = "Nombre de usuario es obligatorio")
    private String username;

    @NotBlank(message = "Contraseña es obligatoria")
    private String password;
}
