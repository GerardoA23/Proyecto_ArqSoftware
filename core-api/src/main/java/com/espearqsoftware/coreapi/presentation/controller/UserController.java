package com.espearqsoftware.coreapi.presentation.controller;

import com.espearqsoftware.coreapi.application.dto.UserRequestDTO;
import com.espearqsoftware.coreapi.application.dto.UserResponseDTO;
import com.espearqsoftware.coreapi.application.service.UserService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * User Controller
 * 
 * Handles user management endpoints:
 * - POST /users - Create user (Public for registration)
 * - GET /users - List all users (ADMIN only)
 * - GET /users/{id} - Get user by ID (USER/ADMIN)
 * - PUT /users/{id} - Update user (USER/ADMIN)
 * - DELETE /users/{id} - Delete user (ADMIN only)
 * - POST /users/{id}/roles - Assign roles (ADMIN only)
 * - GET /users/{id}/roles - Get user roles (USER/ADMIN)
 */
@RestController
@RequestMapping("/users")
@RequiredArgsConstructor
@Slf4j
public class UserController {

    private final UserService userService;

    /**
     * Create new user
     * 
     * Public endpoint for user registration
     * Creates user in both Keycloak and PostgreSQL
     * 
     * @param request User registration data
     * @return Created user response
     */
    @PostMapping
    public ResponseEntity<UserResponseDTO> createUser(@Valid @RequestBody UserRequestDTO request) {
        log.info("REST request to create user: {}", request.getUsername());
        UserResponseDTO response = userService.createUser(request);
        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }

    /**
     * Get user by ID
     * 
     * @param id User UUID
     * @return User data
     */
    @GetMapping("/{id}")
    @PreAuthorize("hasAnyRole('USER', 'ADMIN')")
    public ResponseEntity<UserResponseDTO> getUserById(@PathVariable UUID id) {
        log.info("REST request to get user by ID: {}", id);
        UserResponseDTO response = userService.getUserById(id);
        return ResponseEntity.ok(response);
    }

    /**
     * Get user by username
     * 
     * @param username Username
     * @return User data
     */
    @GetMapping("/username/{username}")
    @PreAuthorize("hasAnyRole('USER', 'ADMIN')")
    public ResponseEntity<UserResponseDTO> getUserByUsername(@PathVariable String username) {
        log.info("REST request to get user by username: {}", username);
        UserResponseDTO response = userService.getUserByUsername(username);
        return ResponseEntity.ok(response);
    }

    /**
     * Get all users
     * 
     * Admin only endpoint
     * 
     * @return List of all users
     */
    @GetMapping
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<List<UserResponseDTO>> getAllUsers() {
        log.info("REST request to get all users");
        List<UserResponseDTO> response = userService.getAllUsers();
        return ResponseEntity.ok(response);
    }

    /**
     * Update user
     * 
     * @param id User UUID
     * @param request Updated user data
     * @return Updated user data
     */
    @PutMapping("/{id}")
    @PreAuthorize("hasAnyRole('USER', 'ADMIN')")
    public ResponseEntity<UserResponseDTO> updateUser(
            @PathVariable UUID id, 
            @Valid @RequestBody UserRequestDTO request) {
        log.info("REST request to update user with ID: {}", id);
        UserResponseDTO response = userService.updateUser(id, request);
        return ResponseEntity.ok(response);
    }

    /**
     * Delete user
     * 
     * Admin only endpoint
     * Deletes user from both Keycloak and PostgreSQL
     * 
     * @param id User UUID
     * @return No content
     */
    @DeleteMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<Void> deleteUser(@PathVariable UUID id) {
        log.info("REST request to delete user with ID: {}", id);
        userService.deleteUser(id);
        return ResponseEntity.noContent().build();
    }

    /**
     * Assign roles to user
     * 
     * Admin only endpoint
     * Assigns roles in Keycloak
     * 
     * @param id User UUID
     * @param request Map with "roles" key containing list of role names
     * @return Success message
     */
    @PostMapping("/{id}/roles")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<Map<String, String>> assignRoles(
            @PathVariable UUID id,
            @RequestBody Map<String, List<String>> request) {
        log.info("REST request to assign roles to user: {}", id);
        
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
     * Get user roles
     * 
     * Returns roles from Keycloak
     * 
     * @param id User UUID
     * @return List of role names
     */
    @GetMapping("/{id}/roles")
    @PreAuthorize("hasAnyRole('USER', 'ADMIN')")
    public ResponseEntity<Map<String, Object>> getUserRoles(@PathVariable UUID id) {
        log.info("REST request to get roles for user: {}", id);
        List<String> roles = userService.getUserRoles(id);
        return ResponseEntity.ok(Map.of(
                "userId", id.toString(),
                "roles", roles
        ));
    }
}
