package com.espearqsoftware.coreapi.infrastructure.security;

import com.espearqsoftware.coreapi.application.dto.auth.LoginRequest;
import com.espearqsoftware.coreapi.application.dto.auth.LoginResponse;
import com.espearqsoftware.coreapi.application.dto.auth.RefreshTokenRequest;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.*;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.stereotype.Service;
import org.springframework.util.LinkedMultiValueMap;
import org.springframework.util.MultiValueMap;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.RestTemplate;

import java.util.Map;

/**
 * Keycloak Authentication Service
 * 
 * Handles authentication operations with Keycloak:
 * - User login (obtain access token)
 * - Token refresh
 * - Logout
 * - Token introspection
 * 
 * Uses Keycloak's OAuth2/OIDC token endpoint directly.
 */
@Service
@RequiredArgsConstructor
@Slf4j
public class KeycloakAuthenticationService {

    private final RestTemplate restTemplate;

    @Value("${keycloak.auth.token-url}")
    private String tokenUrl;

    @Value("${keycloak.auth.logout-url:}")
    private String logoutUrl;

    @Value("${keycloak.auth.client-id}")
    private String clientId;

    @Value("${keycloak.auth.client-secret}")
    private String clientSecret;

    // ============ Authentication Methods ============

    /**
     * Authenticate user and obtain access token
     * 
     * @param request Login credentials
     * @return Login response with access token, refresh token, etc.
     */
    public LoginResponse login(LoginRequest request) {
        try {
            log.info("Attempting to login user: {}", request.getUsername());

            HttpHeaders headers = new HttpHeaders();
            headers.setContentType(MediaType.APPLICATION_FORM_URLENCODED);

            MultiValueMap<String, String> formData = new LinkedMultiValueMap<>();
            formData.add("grant_type", "password");
            formData.add("client_id", clientId);
            
            // Only add client_secret if it's not empty (for public clients)
            if (clientSecret != null && !clientSecret.trim().isEmpty()) {
                formData.add("client_secret", clientSecret);
            }
            
            formData.add("username", request.getUsername());
            formData.add("password", request.getPassword());

            log.debug("Sending login request to Keycloak: tokenUrl={}, clientId={}, username={}", 
                tokenUrl, clientId, request.getUsername());

            HttpEntity<MultiValueMap<String, String>> httpEntity = 
                new HttpEntity<>(formData, headers);

            @SuppressWarnings("rawtypes")
            ResponseEntity<Map> response = restTemplate.postForEntity(
                tokenUrl, 
                httpEntity, 
                Map.class
            );

            if (response.getStatusCode() == HttpStatus.OK && response.getBody() != null) {
                @SuppressWarnings("unchecked")
                Map<String, Object> body = response.getBody();
                
                LoginResponse loginResponse = LoginResponse.builder()
                        .accessToken((String) body.get("access_token"))
                        .tokenType((String) body.get("token_type"))
                        .build();

                log.info("User logged in successfully: {}", request.getUsername());
                return loginResponse;
            }

            throw new RuntimeException("Failed to login: Invalid response from Keycloak");

        } catch (HttpClientErrorException.Unauthorized e) {
            log.error("Invalid credentials for user {}", request.getUsername());
            throw new BadCredentialsException("Invalid username or password");
        } catch (HttpClientErrorException e) {
            log.error("HTTP error during login for user {}: {} - {}", 
                request.getUsername(), e.getStatusCode(), e.getMessage());
            throw new BadCredentialsException("Authentication failed: " + e.getMessage());
        } catch (BadCredentialsException e) {
            throw e; // Re-throw to be caught by GlobalExceptionHandler
        } catch (Exception e) {
            log.error("Error during login for user {}: {}", request.getUsername(), e.getMessage(), e);
            throw new RuntimeException("Authentication service unavailable. Please try again later.");
        }
    }

    /**
     * Refresh access token using refresh token
     * 
     * @param request Refresh token request
     * @return New login response with fresh tokens
     */
    public LoginResponse refreshToken(RefreshTokenRequest request) {
        try {
            log.info("Refreshing access token");

            HttpHeaders headers = new HttpHeaders();
            headers.setContentType(MediaType.APPLICATION_FORM_URLENCODED);

            MultiValueMap<String, String> formData = new LinkedMultiValueMap<>();
            formData.add("grant_type", "refresh_token");
            formData.add("client_id", clientId);
            
            // Only add client_secret if it's not empty (for public clients)
            if (clientSecret != null && !clientSecret.trim().isEmpty()) {
                formData.add("client_secret", clientSecret);
            }
            
            formData.add("refresh_token", request.getRefreshToken());

            HttpEntity<MultiValueMap<String, String>> httpEntity = 
                new HttpEntity<>(formData, headers);

            @SuppressWarnings("rawtypes")
            ResponseEntity<Map> response = restTemplate.postForEntity(
                tokenUrl, 
                httpEntity, 
                Map.class
            );

            if (response.getStatusCode() == HttpStatus.OK && response.getBody() != null) {
                @SuppressWarnings("unchecked")
                Map<String, Object> body = response.getBody();
                
                LoginResponse loginResponse = LoginResponse.builder()
                        .accessToken((String) body.get("access_token"))
                        .tokenType((String) body.get("token_type"))
                        .build();

                log.info("Token refreshed successfully");
                return loginResponse;
            }

            throw new RuntimeException("Failed to refresh token: Invalid response from Keycloak");

        } catch (Exception e) {
            log.error("Error refreshing token: {}", e.getMessage(), e);
            throw new RuntimeException("Token refresh failed: " + e.getMessage());
        }
    }

    /**
     * Logout user (invalidate tokens)
     * 
     * @param refreshToken Refresh token to invalidate
     */
    public void logout(String refreshToken) {
        try {
            if (logoutUrl == null || logoutUrl.isEmpty()) {
                log.warn("Logout URL not configured, skipping server-side logout");
                return;
            }

            log.info("Logging out user");

            HttpHeaders headers = new HttpHeaders();
            headers.setContentType(MediaType.APPLICATION_FORM_URLENCODED);

            MultiValueMap<String, String> formData = new LinkedMultiValueMap<>();
            formData.add("client_id", clientId);
            formData.add("client_secret", clientSecret);
            formData.add("refresh_token", refreshToken);

            HttpEntity<MultiValueMap<String, String>> httpEntity = 
                new HttpEntity<>(formData, headers);

            restTemplate.postForEntity(logoutUrl, httpEntity, Void.class);
            
            log.info("User logged out successfully");

        } catch (Exception e) {
            log.error("Error during logout: {}", e.getMessage(), e);
            // Don't throw exception on logout failure
        }
    }

    /**
     * Validate if access token is still valid
     * 
     * @param accessToken Access token to validate
     * @return true if token is valid
     */
    public boolean validateToken(String accessToken) {
        try {
            // In a real implementation, you would call Keycloak's introspect endpoint
            // For now, we'll just check if token is not null and not empty
            return accessToken != null && !accessToken.isEmpty();
        } catch (Exception e) {
            log.error("Error validating token: {}", e.getMessage(), e);
            return false;
        }
    }
}
