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
 * User Context Service
 * 
 * Provides access to the current authenticated user's information from JWT token.
 * This service extracts user details from the Security Context.
 */
@Service
@RequiredArgsConstructor
@Slf4j
public class UserContextService {

    // ============ Public Methods ============

    /**
     * Get the current user's ID from JWT token
     * 
     * @return User ID (sub claim) or null if not authenticated
     */
    public String getUserId() {
        return getJwtClaim("sub").orElse(null);
    }

    /**
     * Get the current user's username from JWT token
     * 
     * @return Username (preferred_username claim) or null if not authenticated
     */
    public String getUsername() {
        return getJwtClaim("preferred_username")
                .or(() -> getJwtClaim("username"))
                .orElse(null);
    }

    /**
     * Get the current user's email from JWT token
     * 
     * @return Email or null if not authenticated
     */
    public String getEmail() {
        return getJwtClaim("email").orElse(null);
    }

    /**
     * Get the current user's first name from JWT token
     * 
     * @return First name (given_name claim) or null if not authenticated
     */
    public String getFirstName() {
        return getJwtClaim("given_name").orElse(null);
    }

    /**
     * Get the current user's last name from JWT token
     * 
     * @return Last name (family_name claim) or null if not authenticated
     */
    public String getLastName() {
        return getJwtClaim("family_name").orElse(null);
    }

    /**
     * Get the current user's full name from JWT token
     * 
     * @return Full name or null if not authenticated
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
     * Get the current user's roles from JWT token
     * 
     * @return List of roles with ROLE_ prefix
     */
    public List<String> getRoles() {
        return getCurrentAuthentication()
                .map(auth -> auth.getAuthorities().stream()
                        .map(Object::toString)
                        .toList())
                .orElse(List.of());
    }

    /**
     * Check if current user has a specific role
     * 
     * @param role Role name (without ROLE_ prefix)
     * @return true if user has the role
     */
    public boolean hasRole(String role) {
        String roleWithPrefix = role.startsWith("ROLE_") ? role : "ROLE_" + role;
        return getRoles().contains(roleWithPrefix);
    }

    /**
     * Check if user is authenticated
     * 
     * @return true if user is authenticated
     */
    public boolean isAuthenticated() {
        return getCurrentAuthentication()
                .map(Authentication::isAuthenticated)
                .orElse(false);
    }

    /**
     * Get the complete JWT token
     * 
     * @return Jwt object or null if not authenticated
     */
    public Jwt getJwtToken() {
        return getCurrentAuthentication()
                .filter(auth -> auth.getPrincipal() instanceof Jwt)
                .map(auth -> (Jwt) auth.getPrincipal())
                .orElse(null);
    }

    // ============ Private Methods ============

    /**
     * Get current authentication from Security Context
     * 
     * @return Optional of Authentication
     */
    private Optional<Authentication> getCurrentAuthentication() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication == null || !authentication.isAuthenticated()) {
            return Optional.empty();
        }
        return Optional.of(authentication);
    }

    /**
     * Get a specific claim from JWT token
     * 
     * @param claimName Name of the claim
     * @return Optional of claim value as String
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
