package com.espearqsoftware.coreapi.presentation.controller;

import io.swagger.v3.oas.annotations.Hidden;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.HashMap;
import java.util.Map;

@RestController
@RequestMapping("/health")
@Slf4j
@Hidden
public class HealthController {

    @GetMapping
    public ResponseEntity<Map<String, String>> health() {
        log.debug("Health check endpoint called");
        Map<String, String> response = new HashMap<>();
        response.put("status", "UP");
        response.put("service", "core-api");
        response.put("message", "Service is running");
        return ResponseEntity.ok(response);
    }
}
