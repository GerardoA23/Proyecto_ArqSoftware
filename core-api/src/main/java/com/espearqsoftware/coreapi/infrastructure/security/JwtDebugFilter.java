package com.espearqsoftware.coreapi.infrastructure.security;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;

@Component
@Slf4j
public class JwtDebugFilter extends OncePerRequestFilter {

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain filterChain) 
            throws ServletException, IOException {
        
        String path = request.getRequestURI();
        String authHeader = request.getHeader("Authorization");
        
        log.debug("=== JWT Debug Filter ===");
        log.debug("Path: {}", path);
        log.debug("Authorization Header: {}", authHeader != null ? "Present" : "MISSING");
        
        if (authHeader != null) {
            log.debug("Full Authorization Header: '{}'", authHeader.length() > 50 ? 
                     authHeader.substring(0, 50) + "..." : authHeader);
            
            if (authHeader.startsWith("Bearer ")) {
                String token = authHeader.substring(7);
                log.debug("Token extracted (length: {})", token.length());
                log.debug("Token starts with: '{}'", token.substring(0, Math.min(30, token.length())));
                
                // Check if token was incorrectly included with "Bearer" prefix again
                if (token.startsWith("Bearer ")) {
                    log.error("PROBLEM DETECTED: Token contains 'Bearer ' prefix. User sent 'Bearer Bearer <token>'");
                }
            } else {
                log.warn("Authorization header present but doesn't start with 'Bearer ': '{}'", authHeader);
            }
        }
        
        filterChain.doFilter(request, response);
    }
}
