package com.espearqsoftware.coreapi.presentation.controller;

import com.espearqsoftware.coreapi.application.dto.UserRequestDTO;
import com.espearqsoftware.coreapi.application.dto.UserResponseDTO;
import com.espearqsoftware.coreapi.application.service.UserService;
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
 * User Management Controller
 * 
 * Handles user management endpoints (all protected):
 * - GET /api/users - List all users (ADMIN only)
 * - GET /api/users/{id} - Get user by ID
 * - PUT /api/users/{id} - Update user
 * - DELETE /api/users/{id} - Delete user (ADMIN only)
 * - POST /api/users/{id}/roles - Assign roles (ADMIN only)
 * - GET /api/users/{id}/roles - Get user roles
 * 
 * Note: User registration is handled by AuthController at /api/auth/register
 */
@RestController
@RequestMapping("/api/users")
@RequiredArgsConstructor
@Slf4j
@Tag(name = "Users", description = "User management endpoints (protected)")
public class UserController {

    private final UserService userService;

    /**
     * Get all users
     * 
     * Admin only endpoint
     * 
     * @return List of all users
     */
    @GetMapping
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(summary = "List all users", description = "Get all users (Admin only)")
    public ResponseEntity<List<UserResponseDTO>> getAllUsers() {
        log.info("REST request to get all users");
        List<UserResponseDTO> response = userService.getAllUsers();
        return ResponseEntity.ok(response);
    }

    /**
     * Get user by ID
     * 
     * @param id User UUID
     * @return User data
     */
    @GetMapping("/{id}")
    @PreAuthorize("isAuthenticated()")
    @Operation(summary = "Get user by ID", description = "Retrieve user information by UUID")
    public ResponseEntity<UserResponseDTO> getUserById(@PathVariable UUID id) {
        log.info("REST request to get user by ID: {}", id);
        UserResponseDTO response = userService.getUserById(id);
        return ResponseEntity.ok(response);
    }

    /**
     * Update user
     * 
     * @param id User UUID
     * @param request Updated user data
     * @return Updated user response
     */
    @PutMapping("/{id}")
    @PreAuthorize("isAuthenticated()")
    @Operation(summary = "Update user", description = "Update user information")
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
    @Operation(summary = "Delete user", description = "Delete user (Admin only)")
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
    @Operation(summary = "Assign roles", description = "Assign roles to user (Admin only)")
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
    @PreAuthorize("isAuthenticated()")
    @Operation(summary = "Get user roles", description = "Get roles assigned to user")
    public ResponseEntity<Map<String, Object>> getUserRoles(@PathVariable UUID id) {
        log.info("REST request to get roles for user: {}", id);
        List<String> roles = userService.getUserRoles(id);
        return ResponseEntity.ok(Map.of(
                "userId", id.toString(),
                "roles", roles
        ));
    }
}
