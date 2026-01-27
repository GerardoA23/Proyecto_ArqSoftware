package com.espearqsoftware.coreapi.presentation.controller;

import com.espearqsoftware.coreapi.application.dto.UserRequestDTO;
import com.espearqsoftware.coreapi.application.dto.UserResponseDTO;
import com.espearqsoftware.coreapi.application.dto.auth.LoginRequest;
import com.espearqsoftware.coreapi.application.dto.auth.LoginResponse;
import com.espearqsoftware.coreapi.application.service.UserService;
import com.espearqsoftware.coreapi.infrastructure.security.KeycloakAuthenticationService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;

/**
 * Controlador de autenticación y registro de usuarios
 */
@RestController
@RequestMapping("/api/auth")
@RequiredArgsConstructor
@Slf4j
@Tag(name = "Authentication-Login", description = "Authentication and registration endpoints")
public class AuthController {

    private final UserService userService;
    private final KeycloakAuthenticationService keycloakAuthService;

    /**
     * Registrar nuevo usuario
     */
    @PostMapping("/register")
    @Operation(summary = "Registrar nuevo usuario", description = "Punto final público para registrar un nuevo usuario en el sistema")
    public ResponseEntity<UserResponseDTO> register(@Valid @RequestBody UserRequestDTO request) {
        UserResponseDTO response = userService.createUser(request);
        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }

    /**
     * Iniciar sesión de usuario
     */
    @PostMapping("/login")
    @Operation(summary = "Iniciar sesión de usuario", description = "Autenticar usuario y obtener token de acceso JWT")
    public ResponseEntity<LoginResponse> login(@Valid @RequestBody LoginRequest request) {
        LoginResponse response = keycloakAuthService.login(request);
        return ResponseEntity.ok(response);
    }

    /**
     * Obtener información del usuario autenticado
     */
    @GetMapping("/who-am-i")
    @PreAuthorize("isAuthenticated()")
    @Operation(summary = "Obtener usuario actual", description = "Devuelve información sobre el usuario autenticado desde el token JWT")
    public ResponseEntity<UserResponseDTO> whoAmI() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();

        // Extraer información del usuario desde el token JWT
        if (authentication.getPrincipal() instanceof Jwt jwt) {
            String username = jwt.getClaimAsString("preferred_username");
            String keycloakId = jwt.getSubject();
            
            log.info("Obteniendo datos del usuario: {} (ID de Keycloak: {})", username, keycloakId);
            
            // Obtener usuario de la base de datos usando ID de Keycloak
            UserResponseDTO response = userService.getUserByKeycloakId(keycloakId);
            return ResponseEntity.ok(response);
        }

        // Alternativa: intentar obtener por nombre de usuario desde la autenticación
        String username = authentication.getName();
        log.info("JWT no encontrado, obteniendo usuario por nombre de usuario: {}", username);
        UserResponseDTO response = userService.getUserByUsername(username);
        return ResponseEntity.ok(response);
    }
}
