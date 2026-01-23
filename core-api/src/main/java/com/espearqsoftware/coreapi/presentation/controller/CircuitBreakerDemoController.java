package com.espearqsoftware.coreapi.presentation.controller;

import com.espearqsoftware.coreapi.application.service.ExternalServiceClient;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.Hidden;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.HashMap;
import java.util.Map;
import java.util.concurrent.CompletableFuture;

/**
 * Controlador para demostrar el Circuit Breaker
 */
@RestController
@RequestMapping("/api/v1/circuit-breaker")
@RequiredArgsConstructor
@Slf4j
@Hidden
public class CircuitBreakerDemoController {

    private final ExternalServiceClient externalServiceClient;

    /**
     * Endpoint para probar el Circuit Breaker
     * Simula llamada a servicio externo
     */
    @GetMapping("/test")
    @Operation(
        summary = "Probar Circuit Breaker",
        description = "Realiza una llamada a un servicio externo con Circuit Breaker, Retry y fallback automático"
    )
    @ApiResponses(value = {
        @ApiResponse(responseCode = "200", description = "Llamada exitosa al servicio externo"),
        @ApiResponse(responseCode = "500", description = "Error en la llamada al servicio externo")
    })
    public ResponseEntity<Map<String, Object>> testCircuitBreaker(
            @Parameter(description = "URL del endpoint externo a llamar", example = "https://jsonplaceholder.typicode.com/posts/1")
            @RequestParam(defaultValue = "https://jsonplaceholder.typicode.com/posts/1") String endpoint) {
        
        log.info("Testing Circuit Breaker with endpoint: {}", endpoint);
        
        try {
            String response = externalServiceClient.callExternalService(endpoint);
            
            Map<String, Object> result = new HashMap<>();
            result.put("status", "success");
            result.put("message", "External service call successful");
            result.put("response", response);
            
            return ResponseEntity.ok(result);
            
        } catch (Exception e) {
            log.error("Circuit Breaker test failed: {}", e.getMessage());
            
            Map<String, Object> result = new HashMap<>();
            result.put("status", "error");
            result.put("message", "External service call failed");
            result.put("error", e.getMessage());
            
            return ResponseEntity.internalServerError().body(result);
        }
    }

    /**
     * Endpoint para probar el Circuit Breaker de forma asíncrona
     */
    @GetMapping("/test-async")
    @Operation(
        summary = "Probar Circuit Breaker asíncrono",
        description = "Realiza una llamada asíncrona con Circuit Breaker y TimeLimiter"
    )
    public CompletableFuture<ResponseEntity<Map<String, Object>>> testCircuitBreakerAsync(
            @Parameter(description = "URL del endpoint externo a llamar")
            @RequestParam(defaultValue = "https://jsonplaceholder.typicode.com/posts/1") String endpoint) {
        
        log.info("Testing Circuit Breaker asynchronously with endpoint: {}", endpoint);
        
        return externalServiceClient.callExternalServiceAsync(endpoint)
            .thenApply(response -> {
                Map<String, Object> result = new HashMap<>();
                result.put("status", "success");
                result.put("message", "Async external service call successful");
                result.put("response", response);
                return ResponseEntity.ok(result);
            })
            .exceptionally(ex -> {
                log.error("Async Circuit Breaker test failed: {}", ex.getMessage());
                Map<String, Object> result = new HashMap<>();
                result.put("status", "error");
                result.put("message", "Async external service call failed");
                result.put("error", ex.getMessage());
                return ResponseEntity.internalServerError().body(result);
            });
    }

    /**
     * Endpoint para simular fallo (para activar el Circuit Breaker)
     */
    @GetMapping("/test-failure")
    @Operation(
        summary = "Forzar fallo del Circuit Breaker",
        description = "Llama a un servicio inexistente para activar el Circuit Breaker. Ejecuta 5 veces para abrir el circuito."
    )
    @ApiResponse(responseCode = "200", description = "Respuesta del fallback o fallo esperado")
    public ResponseEntity<Map<String, Object>> testCircuitBreakerFailure() {
        log.info("Testing Circuit Breaker with forced failure");
        
        // URL inválida para forzar el fallo
        String invalidEndpoint = "http://localhost:9999/non-existent-service";
        
        try {
            String response = externalServiceClient.callExternalService(invalidEndpoint);
            
            Map<String, Object> result = new HashMap<>();
            result.put("status", "unexpected_success");
            result.put("response", response);
            
            return ResponseEntity.ok(result);
            
        } catch (Exception e) {
            Map<String, Object> result = new HashMap<>();
            result.put("status", "expected_failure");
            result.put("message", "Circuit Breaker activated after multiple failures");
            result.put("info", "Call this endpoint multiple times to open the circuit");
            
            return ResponseEntity.ok(result);
        }
    }

    /**
     * Endpoint para obtener el estado del cliente
     */
    @GetMapping("/health")
    @Operation(
        summary = "Health check del Circuit Breaker",
        description = "Verifica el estado del servicio de Circuit Breaker"
    )
    @ApiResponse(responseCode = "200", description = "Servicio operativo")
    public ResponseEntity<Map<String, String>> getHealth() {
        Map<String, String> health = new HashMap<>();
        health.put("status", "UP");
        health.put("service", "Circuit Breaker Demo");
        health.put("message", externalServiceClient.getHealthStatus());
        
        return ResponseEntity.ok(health);
    }
}
