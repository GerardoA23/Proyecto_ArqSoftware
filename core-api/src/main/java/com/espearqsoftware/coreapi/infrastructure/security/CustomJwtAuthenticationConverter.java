package com.espearqsoftware.coreapi.infrastructure.security;

import com.espearqsoftware.coreapi.domain.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.core.convert.converter.Converter;
import org.springframework.security.authentication.AbstractAuthenticationToken;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

import java.util.Collection;
import java.util.HashSet;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * Custom JWT Authentication Converter
 * 
 * Loads user roles from database and adds them as GrantedAuthorities
 */
@Component
@ConditionalOnProperty(
    prefix = "spring.security.oauth2.resourceserver.jwt",
    name = "issuer-uri"
)
@RequiredArgsConstructor
@Slf4j
public class CustomJwtAuthenticationConverter implements Converter<Jwt, AbstractAuthenticationToken> {

    private final UserRepository userRepository;

    @Override
    public AbstractAuthenticationToken convert(Jwt jwt) {
        Collection<GrantedAuthority> authorities = extractAuthorities(jwt);
        return new JwtAuthenticationToken(jwt, authorities);
    }

    private Collection<GrantedAuthority> extractAuthorities(Jwt jwt) {
        Set<GrantedAuthority> authorities = new HashSet<>();

        // Extract username from JWT (Keycloak uses 'preferred_username')
        String username = jwt.getClaimAsString("preferred_username");
        
        if (username != null) {
            log.debug("Loading roles for user: {}", username);
            
            // Load user from database with roles
            userRepository.findByUsername(username).ifPresent(user -> {
                // Convert roles to Spring Security authorities
                Set<GrantedAuthority> roleAuthorities = user.getRoles().stream()
                    .map(role -> new SimpleGrantedAuthority("ROLE_" + role.getName()))
                    .collect(Collectors.toSet());
                
                authorities.addAll(roleAuthorities);
                log.debug("User {} has roles: {}", username, roleAuthorities);
            });
        }

        // Also include default scope authorities from JWT
        Collection<String> scopes = jwt.getClaimAsStringList("scope");
        if (scopes != null) {
            Set<GrantedAuthority> scopeAuthorities = scopes.stream()
                .map(scope -> new SimpleGrantedAuthority("SCOPE_" + scope))
                .collect(Collectors.toSet());
            authorities.addAll(scopeAuthorities);
        }

        return authorities;
    }
}
