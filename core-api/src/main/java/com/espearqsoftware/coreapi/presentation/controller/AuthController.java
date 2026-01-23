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
 * Authentication Controller
 * 
 * Handles authentication and registration endpoints:
 * - POST /api/auth/register - Public registration endpoint
 * - POST /api/auth/login - Public login endpoint (returns JWT)
 * - GET /api/auth/who-am-i - Protected endpoint to get current user info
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
     * Register new user
     * 
     * Public endpoint for user registration.
     * Creates user in both Keycloak and PostgreSQL.
     * 
     * @param request User registration data
     * @return Created user response
     */
    @PostMapping("/register")
    @Operation(summary = "Register new user", description = "Public endpoint to register a new user in the system")
    public ResponseEntity<UserResponseDTO> register(@Valid @RequestBody UserRequestDTO request) {
        log.info("REST request to register user: {}", request.getUsername());
        UserResponseDTO response = userService.createUser(request);
        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }

    /**
     * Login user
     * 
     * Public endpoint for user authentication.
     * Returns JWT access token and refresh token from Keycloak.
     * 
     * @param request Login credentials (username and password)
     * @return Login response with access token, refresh token, and token metadata
     */
    @PostMapping("/login")
    @Operation(summary = "User login", description = "Authenticate user and obtain JWT access token")
    public ResponseEntity<LoginResponse> login(@Valid @RequestBody LoginRequest request) {
        log.info("REST request to login user: {}", request.getUsername());
        LoginResponse response = keycloakAuthService.login(request);
        return ResponseEntity.ok(response);
    }

    /**
     * Get current authenticated user information
     * 
     * Protected endpoint that requires valid JWT token.
     * Returns information about the currently authenticated user.
     * 
     * @return Current user data
     */
    @GetMapping("/who-am-i")
    @PreAuthorize("isAuthenticated()")
    @Operation(summary = "Get current user", description = "Returns information about the authenticated user from JWT token")
    public ResponseEntity<UserResponseDTO> whoAmI() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        
        log.info("REST request to get current user info. Principal: {}", authentication.getName());

        // Extract user info from JWT token
        if (authentication.getPrincipal() instanceof Jwt jwt) {
            String username = jwt.getClaimAsString("preferred_username");
            String keycloakId = jwt.getSubject();
            
            log.info("Fetching user data for: {} (Keycloak ID: {})", username, keycloakId);
            
            // Get user from database using Keycloak ID
            UserResponseDTO response = userService.getUserByKeycloakId(keycloakId);
            return ResponseEntity.ok(response);
        }

        // Fallback: try to get by username from authentication
        String username = authentication.getName();
        log.info("JWT not found, fetching user by username: {}", username);
        UserResponseDTO response = userService.getUserByUsername(username);
        return ResponseEntity.ok(response);
    }
}
