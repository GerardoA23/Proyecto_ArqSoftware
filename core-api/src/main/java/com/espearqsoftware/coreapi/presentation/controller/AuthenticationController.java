package com.espearqsoftware.coreapi.presentation.controller;

import com.espearqsoftware.coreapi.application.dto.auth.*;
import com.espearqsoftware.coreapi.infrastructure.security.KeycloakAuthenticationService;
import com.espearqsoftware.coreapi.infrastructure.security.UserContextService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

/**
 * Authentication Controller
 * 
 * Handles authentication endpoints:
 * - POST /api/auth/login - User login
 * - POST /api/auth/refresh - Refresh access token
 * - POST /api/auth/logout - User logout
 * - GET /api/auth/me - Get current user info
 * 
 * These endpoints are public (no JWT required for login/refresh)
 * /me endpoint requires valid JWT token
 */
@RestController
@RequestMapping("/api/auth")
@RequiredArgsConstructor
@Slf4j
public class AuthenticationController {

    private final KeycloakAuthenticationService authenticationService;
    private final UserContextService userContextService;

    /**
     * User login endpoint
     * 
     * Authenticates user with Keycloak and returns access/refresh tokens
     * 
     * @param request Login credentials
     * @return LoginResponse with tokens
     */
    @PostMapping("/login")
    public ResponseEntity<LoginResponse> login(@Valid @RequestBody LoginRequest request) {
        log.info("Login request for user: {}", request.getUsername());
        
        LoginResponse response = authenticationService.login(request);
        
        return ResponseEntity.ok(response);
    }

    /**
     * Refresh token endpoint
     * 
     * Obtains new access token using refresh token
     * 
     * @param request Refresh token
     * @return LoginResponse with new tokens
     */
    @PostMapping("/refresh")
    public ResponseEntity<LoginResponse> refresh(@Valid @RequestBody RefreshTokenRequest request) {
        log.info("Token refresh request");
        
        LoginResponse response = authenticationService.refreshToken(request);
        
        return ResponseEntity.ok(response);
    }

    /**
     * Logout endpoint
     * 
     * Invalidates refresh token in Keycloak
     * 
     * @param request Logout request with refresh token
     * @return Success message
     */
    @PostMapping("/logout")
    public ResponseEntity<Map<String, String>> logout(@Valid @RequestBody LogoutRequest request) {
        log.info("Logout request");
        
        authenticationService.logout(request.getRefreshToken());
        
        return ResponseEntity.ok(Map.of(
            "message", "Logged out successfully"
        ));
    }

    /**
     * Get current user information
     * 
     * Requires valid JWT token in Authorization header
     * Returns information extracted from JWT claims
     * 
     * @return Current user information
     */
    @GetMapping("/me")
    public ResponseEntity<Map<String, Object>> getCurrentUser() {
        log.info("Get current user info request");
        
        if (!userContextService.isAuthenticated()) {
            return ResponseEntity.status(401).body(Map.of(
                "error", "Not authenticated"
            ));
        }

        Map<String, Object> userInfo = Map.of(
            "userId", userContextService.getUserId(),
            "username", userContextService.getUsername(),
            "email", userContextService.getEmail(),
            "firstName", userContextService.getFirstName(),
            "lastName", userContextService.getLastName(),
            "fullName", userContextService.getFullName(),
            "roles", userContextService.getRoles()
        );

        return ResponseEntity.ok(userInfo);
    }
}
