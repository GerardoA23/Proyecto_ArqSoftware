package com.espearqsoftware.coreapi.infrastructure.security;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Optional;

/**
 * Servicio de Contexto de Usuario
 */
@Service
@RequiredArgsConstructor
@Slf4j
public class UserContextService {

    /**
     * Obtener el ID del usuario actual desde el token JWT
     */
    public String getUserId() {
        return getJwtClaim("sub").orElse(null);
    }

    /**
     * Obtener el nombre de usuario actual desde el token JWT
     */
    public String getUsername() {
        return getJwtClaim("preferred_username")
                .or(() -> getJwtClaim("username"))
                .orElse(null);
    }

    /**
     * Obtener el correo electrónico del usuario actual desde el token JWT
     */
    public String getEmail() {
        return getJwtClaim("email").orElse(null);
    }

    /**
     * Obtener el nombre de pila del usuario actual desde el token JWT
     */
    public String getFirstName() {
        return getJwtClaim("given_name").orElse(null);
    }

    /**
     * Obtener el apellido del usuario actual desde el token JWT
     */
    public String getLastName() {
        return getJwtClaim("family_name").orElse(null);
    }

    /**
     * Obtener el nombre completo del usuario actual desde el token JWT
     */
    public String getFullName() {
        return getJwtClaim("name")
                .or(() -> {
                    String firstName = getFirstName();
                    String lastName = getLastName();
                    if (firstName != null && lastName != null) {
                        return Optional.of(firstName + " " + lastName);
                    }
                    return Optional.empty();
                })
                .orElse(null);
    }

    /**
     * Obtener roles del usuario actual
     */
    public List<String> getRoles() {
        return getCurrentAuthentication()
                .map(auth -> auth.getAuthorities().stream()
                        .map(Object::toString)
                        .toList())
                .orElse(List.of());
    }

    /**
     * Verificar si el usuario actual tiene un rol específico
     */
    public boolean hasRole(String role) {
        String roleWithPrefix = role.startsWith("ROLE_") ? role : "ROLE_" + role;
        return getRoles().contains(roleWithPrefix);
    }

    /**
     * Verificar si el usuario está autenticado
     */
    public boolean isAuthenticated() {
        return getCurrentAuthentication()
                .map(Authentication::isAuthenticated)
                .orElse(false);
    }

    /**
     * Obtener el token JWT completo
     */
    public Jwt getJwtToken() {
        return getCurrentAuthentication()
                .filter(auth -> auth.getPrincipal() instanceof Jwt)
                .map(auth -> (Jwt) auth.getPrincipal())
                .orElse(null);
    }

    /**
     * Obtener la autenticación actual del contexto de seguridad
     */
    private Optional<Authentication> getCurrentAuthentication() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication == null || !authentication.isAuthenticated()) {
            return Optional.empty();
        }
        return Optional.of(authentication);
    }

    /**
     * Obtener un reclamo específico del token JWT
     */
    private Optional<String> getJwtClaim(String claimName) {
        Jwt jwt = getJwtToken();
        if (jwt == null) {
            return Optional.empty();
        }
        
        Object claim = jwt.getClaim(claimName);
        return Optional.ofNullable(claim != null ? claim.toString() : null);
    }
}
