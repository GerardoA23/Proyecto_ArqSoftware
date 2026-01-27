package com.espearqsoftware.coreapi.application.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class UserRequestDTO {

    @NotBlank(message = "Nombre de usuario es obligatorio")
    @Size(min = 3, max = 100, message = "Nombre de usuario debe tener entre 3 y 100 caracteres")
    private String username;

    @NotBlank(message = "Correo electrónico es obligatorio")
    @Email(message = "Correo electrónico debe ser válido")
    private String email;

    @NotBlank(message = "Contraseña es obligatoria")
    @Size(min = 6, message = "Contraseña debe tener al menos 6 caracteres")
    private String password;

    private String firstName;
    
    private String lastName;
}
