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
 * Servicio de Autenticación con Keycloak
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


    /**
     * Autenticar usuario y obtener token de acceso
     */
    public LoginResponse login(LoginRequest request) {
        try {
            HttpHeaders headers = new HttpHeaders();
            headers.setContentType(MediaType.APPLICATION_FORM_URLENCODED);

            MultiValueMap<String, String> formData = new LinkedMultiValueMap<>();
            formData.add("grant_type", "password");
            formData.add("client_id", clientId);
            
            if (clientSecret != null && !clientSecret.trim().isEmpty()) {
                formData.add("client_secret", clientSecret);
            }
            
            formData.add("username", request.getUsername());
            formData.add("password", request.getPassword());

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

                return loginResponse;
            }

            throw new RuntimeException("Fallo al autenticar: Respuesta inválida de Keycloak");

        } catch (HttpClientErrorException.Unauthorized e) {
            log.error("Credenciales inválidas para el usuario {}", request.getUsername());
            throw new BadCredentialsException("Invalid username or password");
        } catch (HttpClientErrorException e) {
            log.error("Error HTTP durante el inicio de sesión para el usuario {}: {} - {}", 
                request.getUsername(), e.getStatusCode(), e.getMessage());
            throw new BadCredentialsException("Fallo en la autenticación: " + e.getMessage());
        } catch (BadCredentialsException e) {
            throw e;
        } catch (Exception e) {
            log.error("Error durante el inicio de sesión para el usuario {}: {}", request.getUsername(), e.getMessage(), e);
            throw new RuntimeException("Servicio de autenticación no disponible. Por favor, inténtelo de nuevo más tarde.");
        }
    }

    /**
     * Actualizar token de acceso usando el token de actualización
     */
    public LoginResponse refreshToken(RefreshTokenRequest request) {
        try {
            log.info("Actualizando token de acceso");

            HttpHeaders headers = new HttpHeaders();
            headers.setContentType(MediaType.APPLICATION_FORM_URLENCODED);

            MultiValueMap<String, String> formData = new LinkedMultiValueMap<>();
            formData.add("grant_type", "refresh_token");
            formData.add("client_id", clientId);
            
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
                return loginResponse;
            }

            throw new RuntimeException("Fallo al actualizar el token: Respuesta inválida de Keycloak");

        } catch (Exception e) {
            log.error("Error al actualizar el token: {}", e.getMessage(), e);
            throw new RuntimeException("Fallo al actualizar el token: " + e.getMessage());
        }
    }

    /**
     * Cerrar sesión del usuario (invalidar tokens)
     */
    public void logout(String refreshToken) {
        try {
            if (logoutUrl == null || logoutUrl.isEmpty()) {
                log.warn("URL de cierre de sesión no configurada, omitiendo cierre de sesión del lado del servidor");
                return;
            }

            HttpHeaders headers = new HttpHeaders();
            headers.setContentType(MediaType.APPLICATION_FORM_URLENCODED);

            MultiValueMap<String, String> formData = new LinkedMultiValueMap<>();
            formData.add("client_id", clientId);
            formData.add("client_secret", clientSecret);
            formData.add("refresh_token", refreshToken);

            HttpEntity<MultiValueMap<String, String>> httpEntity = 
                new HttpEntity<>(formData, headers);

            restTemplate.postForEntity(logoutUrl, httpEntity, Void.class);

        } catch (Exception e) {
            log.error("Error durante el cierre de sesión: {}", e.getMessage(), e);
        }
    }

    /**
     * Validar si el token de acceso sigue siendo válido
     */
    public boolean validateToken(String accessToken) {
        try {
            return accessToken != null && !accessToken.isEmpty();
        } catch (Exception e) {
            log.error("Error al validar el token: {}", e.getMessage(), e);
            return false;
        }
    }
}
