package com.espearqsoftware.coreapi.presentation.controller;

import com.espearqsoftware.coreapi.application.dto.UserRequestDTO;
import com.espearqsoftware.coreapi.application.dto.UserResponseDTO;
import com.espearqsoftware.coreapi.application.service.UserService;
import com.espearqsoftware.coreapi.infrastructure.security.UserContextService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * Controlador de gestión de usuarios
 */
@RestController
@RequestMapping("/api/users")
@RequiredArgsConstructor
@Slf4j
@Tag(name = "Users", description = "User management endpoints (protected)")
public class UserController {

    private final UserService userService;
    private final UserContextService userContextService;

    /**
     * Obtener todos los usuarios
     */
    @GetMapping
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(summary = "Listar todos los usuarios", description = "Obtener todos los usuarios (Solo Admin)")
    public ResponseEntity<List<UserResponseDTO>> getAllUsers() {
        List<UserResponseDTO> response = userService.getAllUsers();
        return ResponseEntity.ok(response);
    }

    /**
     * Obtener usuario por ID
     */
    @GetMapping("/{id}")
    @PreAuthorize("isAuthenticated()")
    @Operation(summary = "Obtener usuario por ID", description = "Recuperar información del usuario por UUID")
    public ResponseEntity<UserResponseDTO> getUserById(@PathVariable UUID id) {
        UserResponseDTO response = userService.getUserById(id);
        return ResponseEntity.ok(response);
    }

    /**
     * Actualizar usuario
     */
    @PutMapping("/{id}")
    @PreAuthorize("isAuthenticated()")
    @Operation(summary = "Actualizar usuario", description = "Actualizar información del usuario")
    public ResponseEntity<UserResponseDTO> updateUser(
            @PathVariable UUID id,
            @Valid @RequestBody UserRequestDTO request) {
        UserResponseDTO response = userService.updateUser(id, request);
        return ResponseEntity.ok(response);
    }

    /**
     * Eliminar usuario
     */
    @DeleteMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(summary = "Eliminar usuario", description = "Eliminar usuario (Solo Admin)")
    public ResponseEntity<Void> deleteUser(@PathVariable UUID id) {
        userService.deleteUser(id);
        return ResponseEntity.noContent().build();
    }

    /**
     * Asignar roles a usuario
     */
    @PostMapping("/{id}/roles")
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(summary = "Asignar roles", description = "Asignar roles a usuario (Solo Admin)")
    public ResponseEntity<Map<String, String>> assignRoles(
            @PathVariable UUID id,
            @RequestBody Map<String, List<String>> request) {
        
        List<String> roles = request.get("roles");
        if (roles == null || roles.isEmpty()) {
            return ResponseEntity.badRequest()
                    .body(Map.of("error", "Roles list is required"));
        }
        
        userService.assignRolesToUser(id, roles);
        return ResponseEntity.ok(Map.of(
                "message", "Roles assigned successfully",
                "userId", id.toString(),
                "roles", String.join(", ", roles)
        ));
    }

    /**
     * Obtener roles de usuario
     */
    @GetMapping("/{id}/roles")
    @PreAuthorize("isAuthenticated()")
    @Operation(summary = "Obtener roles de usuario", description = "Obtener roles asignados a usuario")
    public ResponseEntity<Map<String, Object>> getUserRoles(@PathVariable UUID id) {
        List<String> roles = userService.getUserRoles(id);
        return ResponseEntity.ok(Map.of(
                "userId", id.toString(),
                "roles", roles
        ));
    }

    /**
     * Lista de usuarios disponibles para compartir archivos
     */
    @GetMapping("/available")
    @PreAuthorize("isAuthenticated()")
    @Operation(summary = "Lista de usuarios disponibles para compartir", description = "Obtener lista de usuarios para compartir archivos")
    public ResponseEntity<List<Map<String, String>>> getAvailableUsers() {

        String currentUsername = userContextService.getUsername();
        
        List<UserResponseDTO> allUsers = userService.getAllUsers();
        
        List<Map<String, String>> availableUsers = allUsers.stream()
                .filter(user -> {
                    String userUsername = user.getUsername();
                    boolean isCurrentUser = userUsername != null && userUsername.equalsIgnoreCase(currentUsername);
                    if (isCurrentUser) {
                        log.info("Filtering out current user: {}", userUsername);
                    }
                    return !isCurrentUser;
                })
                .map(user -> Map.of(
                        "username", user.getUsername(),
                        "email", user.getEmail() != null ? user.getEmail() : "",
                        "firstName", user.getFirstName() != null ? user.getFirstName() : "",
                        "lastName", user.getLastName() != null ? user.getLastName() : ""
                ))
                .toList();
    
        availableUsers.forEach(user -> log.info("  - {}", user.get("username")));
        return ResponseEntity.ok(availableUsers);
    }
}
