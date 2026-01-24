package com.espearqsoftware.coreapi.infrastructure.security;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.messaging.Message;
import org.springframework.messaging.MessageChannel;
import org.springframework.messaging.simp.stomp.StompCommand;
import org.springframework.messaging.simp.stomp.StompHeaderAccessor;
import org.springframework.messaging.support.ChannelInterceptor;
import org.springframework.messaging.support.MessageHeaderAccessor;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.oauth2.jwt.JwtException;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.stream.Collectors;

@Component
@RequiredArgsConstructor
@Slf4j
public class JwtWebSocketInterceptor implements ChannelInterceptor {

    private final JwtDecoder jwtDecoder;

    // ============ Interceptor Methods ============

    @Override
    public Message<?> preSend(Message<?> message, MessageChannel channel) {
        StompHeaderAccessor accessor = MessageHeaderAccessor.getAccessor(message, StompHeaderAccessor.class);

        if (accessor != null && StompCommand.CONNECT.equals(accessor.getCommand())) {
            String authToken = extractToken(accessor);

            if (authToken != null) {
                try {
                    Jwt jwt = jwtDecoder.decode(authToken);
                    
                    UsernamePasswordAuthenticationToken authentication = createAuthentication(jwt);
                    accessor.setUser(authentication);
                    
                    log.info("WebSocket connection authenticated for user: {}", jwt.getSubject());
                } catch (JwtException e) {
                    log.error("JWT validation failed: {}", e.getMessage());
                    throw new RuntimeException("Invalid JWT token", e);
                }
            } else {
                log.warn("No JWT token found in WebSocket connection");
                throw new RuntimeException("Authentication required");
            }
        }

        return message;
    }

    // ============ Private Methods ============

    private String extractToken(StompHeaderAccessor accessor) {
        // Try to get token from Authorization header
        List<String> authHeaders = accessor.getNativeHeader("Authorization");
        if (authHeaders != null && !authHeaders.isEmpty()) {
            String token = authHeaders.get(0);
            // Handle both "Bearer <token>" and just "<token>"
            if (token.startsWith("Bearer ")) {
                return token.substring(7);
            }
            // If no "Bearer " prefix, assume it's the raw token
            return token;
        }

        // Try to get token from custom header (for compatibility)
        List<String> tokenHeaders = accessor.getNativeHeader("X-Authorization");
        if (tokenHeaders != null && !tokenHeaders.isEmpty()) {
            return tokenHeaders.get(0);
        }

        return null;
    }

    private UsernamePasswordAuthenticationToken createAuthentication(Jwt jwt) {
        String username = jwt.getClaimAsString("preferred_username");
        if (username == null) {
            username = jwt.getSubject();
        }

        List<SimpleGrantedAuthority> authorities = extractAuthorities(jwt);

        return new UsernamePasswordAuthenticationToken(username, null, authorities);
    }

    private List<SimpleGrantedAuthority> extractAuthorities(Jwt jwt) {
        Object realmAccessObj = jwt.getClaim("realm_access");
        if (realmAccessObj instanceof java.util.Map) {
            @SuppressWarnings("unchecked")
            java.util.Map<String, Object> realmAccess = (java.util.Map<String, Object>) realmAccessObj;
            Object rolesObj = realmAccess.get("roles");
            if (rolesObj instanceof List) {
                @SuppressWarnings("unchecked")
                List<String> roles = (List<String>) rolesObj;
                return roles.stream()
                        .map(role -> new SimpleGrantedAuthority("ROLE_" + role.toUpperCase()))
                        .collect(Collectors.toList());
            }
        }
        return List.of();
    }
}
