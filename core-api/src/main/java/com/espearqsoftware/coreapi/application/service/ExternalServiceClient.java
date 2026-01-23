package com.espearqsoftware.coreapi.application.service;

import io.github.resilience4j.circuitbreaker.annotation.CircuitBreaker;
import io.github.resilience4j.retry.annotation.Retry;
import io.github.resilience4j.timelimiter.annotation.TimeLimiter;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestTemplate;

import java.util.concurrent.CompletableFuture;

/**
 * Servicio de demostración para Circuit Breaker
 * Simula llamadas a un servicio externo con manejo de fallos
 */
@Service
@RequiredArgsConstructor
@Slf4j
public class ExternalServiceClient {

    private final RestTemplate restTemplate;

    // ============ Circuit Breaker Demo ============

    @CircuitBreaker(name = "externalService", fallbackMethod = "fallbackResponse")
    @Retry(name = "externalService")
    public String callExternalService(String endpoint) {
        log.info("Calling external service: {}", endpoint);
        
        // Simula llamada a servicio externo
        try {
            String response = restTemplate.getForObject(endpoint, String.class);
            log.info("External service response received successfully");
            return response;
        } catch (Exception e) {
            log.error("Error calling external service: {}", e.getMessage());
            throw e;
        }
    }

    @CircuitBreaker(name = "externalService", fallbackMethod = "fallbackAsyncResponse")
    @TimeLimiter(name = "externalService")
    public CompletableFuture<String> callExternalServiceAsync(String endpoint) {
        log.info("Calling external service asynchronously: {}", endpoint);
        
        return CompletableFuture.supplyAsync(() -> {
            try {
                String response = restTemplate.getForObject(endpoint, String.class);
                log.info("External service async response received successfully");
                return response;
            } catch (Exception e) {
                log.error("Error calling external service async: {}", e.getMessage());
                throw new RuntimeException(e);
            }
        });
    }

    // ============ Fallback Methods ============

    /**
     * Método fallback cuando el Circuit Breaker está abierto o hay error
     */
    @SuppressWarnings("unused")
    private String fallbackResponse(String endpoint, Exception ex) {
        log.warn("Circuit Breaker activated - Fallback method called for: {}", endpoint);
        log.warn("Error: {}", ex.getMessage());
        
        return String.format(
            "{\"status\":\"fallback\",\"message\":\"Service temporarily unavailable\",\"endpoint\":\"%s\"}", 
            endpoint
        );
    }

    @SuppressWarnings("unused")
    private CompletableFuture<String> fallbackAsyncResponse(String endpoint, Exception ex) {
        log.warn("Circuit Breaker activated - Async fallback method called for: {}", endpoint);
        log.warn("Error: {}", ex.getMessage());
        
        return CompletableFuture.completedFuture(
            String.format(
                "{\"status\":\"fallback\",\"message\":\"Service temporarily unavailable\",\"endpoint\":\"%s\"}", 
                endpoint
            )
        );
    }

    // ============ Status Check ============

    public String getHealthStatus() {
        return "External Service Client is healthy";
    }
}
