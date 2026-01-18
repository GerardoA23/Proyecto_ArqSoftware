package com.espearqsoftware.gateway.controller;

import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.Map;

/**
 * Controlador de fallback cuando el Circuit Breaker se activa
 */
@RestController
@RequestMapping("/fallback")
@Slf4j
public class FallbackController {

    @GetMapping("/core-api")
    public ResponseEntity<Map<String, Object>> coreApiFallback() {
        log.warn("Circuit Breaker activated - Fallback response for core-api");
        
        Map<String, Object> response = new HashMap<>();
        response.put("status", "fallback");
        response.put("message", "Core API is temporarily unavailable. Please try again later.");
        response.put("timestamp", LocalDateTime.now().toString());
        response.put("service", "api-gateway");
        
        return ResponseEntity
                .status(HttpStatus.SERVICE_UNAVAILABLE)
                .body(response);
    }

    @GetMapping("/health")
    public ResponseEntity<Map<String, String>> health() {
        Map<String, String> health = new HashMap<>();
        health.put("status", "UP");
        health.put("service", "Fallback Controller");
        health.put("message", "Fallback endpoints are operational");
        
        return ResponseEntity.ok(health);
    }
}
