package com.espearqsoftware.coreapi.infrastructure.config;

import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.servers.Server;
import io.swagger.v3.oas.models.security.SecurityScheme;
import io.swagger.v3.oas.models.security.SecurityRequirement;
import io.swagger.v3.oas.models.Components;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.util.List;

/**
 * Configuración de OpenAPI (Swagger) para documentación de API
 */
@Configuration
public class OpenApiConfig {

    @Bean
    public OpenAPI customOpenAPI() {
        return new OpenAPI()
            .info(new Info()
                .title("Core API - Proyecto EspeArqSoftware")
                .version("1.0.0")
                .description("""
                    API REST del sistema distribuido de gestión de archivos.
                    
                    **Características:**
                    - Clean Architecture
                    - Circuit Breaker con Resilience4j
                    - Integración con MinIO, PostgreSQL, MongoDB, Redis
                    - Autenticación JWT
                    """))
            .servers(List.of(
                new Server()
                    .url("http://localhost:8081")
                    .description("Servidor Local - Core API"),
                new Server()
                    .url("http://localhost:8080/api")
                    .description("API Gateway")))
            .components(new Components()
                .addSecuritySchemes("bearer-jwt", new SecurityScheme()
                    .type(SecurityScheme.Type.HTTP)
                    .scheme("bearer")
                    .bearerFormat("JWT")
                    .in(SecurityScheme.In.HEADER)
                    .name("Authorization")))
            .addSecurityItem(new SecurityRequirement()
                .addList("bearer-jwt"));
    }
}
