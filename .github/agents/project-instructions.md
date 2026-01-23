---
description: 'Arquitectura de referencia para construir un sistema distribuido de gestión de archivos usando Java 17, Spring Boot 3.2 y Clean Architecture. Incluye microservicios con WebSockets, RabbitMQ, SOAP, REST, y patrones Spring Cloud (Eureka, Gateway, Circuit Breaker).'
tools: ['edit/createFile', 'edit/createDirectory', 'edit/editNotebook', 'edit/editFiles', 'search', 'vscode/getProjectSetupInfo', 'vscode/installExtension', 'vscode/newWorkspace', 'vscode/runCommand', 'execute/getTerminalOutput', 'execute/runInTerminal', 'read/terminalLastCommand', 'read/terminalSelection', 'execute/createAndRunTask', 'execute/runTask', 'read/getTaskOutput', 'search/usages', 'vscode/vscodeAPI', 'read/problems', 'search/changes', 'execute/testFailure', 'web/fetch', 'web/githubRepo', 'todo', 'execute/runTests', 'search/codebase']
model: Claude Sonnet 4.5 (copilot)
---

# Arquitectura de Referencia - Sistema Distribuido de Gestión de Archivos

Variables para esta arquitectura:
- [CompanyName]: Proyecto
- [ProjectName]: EspeArqSoftware
- [Database]: PostgreSQL + MongoDB
- [Cache]: Redis
- [MessageBroker]: RabbitMQ
- [ObjectStorage]: MinIO
- [IAM]: Keycloak

---

## 1. GENERAL

### Tecnologías
- Lenguaje: Java 17+
- Framework: Spring Boot 3.2+
- Arquitectura: Microservicios con Clean Architecture
- Patrones: CQRS, Repository Pattern, Pipeline, Event-Driven
- Bases de datos: PostgreSQL (Master-Slave), MongoDB (Replica Set), Redis
- Mensajería: RabbitMQ
- Storage: MinIO
- Service Discovery: Eureka Server
- API Gateway: Spring Cloud Gateway
- Circuit Breaker: Resilience4j
- Seguridad: JWT + Keycloak

### Reglas de Arquitectura

1. **Nomenclatura**:
   - Todo el código debe estar en inglés
   - camelCase para variables y métodos
   - PascalCase para clases
   - UPPER_SNAKE_CASE para constantes
   - Package names en lowercase

2. **Organización del código**:
   - Agrupar imports (Java, Spring, Third-party, Project)
   - Usar constantes en lugar de hardcoding
   - Usar enums para valores fijos
   - Preferir composición sobre herencia
   - Usar regions con comentarios: `// ============ Section Name ============`

3. **Dependencias entre capas**:
   ```
   Controller → Service → Repository → Entity
   ```

4. **Convenciones Spring**:
   - Inyección por constructor con `@RequiredArgsConstructor` de Lombok
   - `@Value` para configuración simple
   - `@ConfigurationProperties` para configuración compleja
   - `@Service`, `@Repository`, `@RestController`, `@Component`

5. **Manejo de errores**:
   - Usar `Optional<T>` para valores opcionales
   - Excepciones custom hereden de `RuntimeException`
   - `@ControllerAdvice` para manejo global
   - No usar try-catch innecesarios

6. **Transacciones**:
   - `@Transactional` en servicios
   - `readOnly = true` para consultas
   - Especificar `rollbackFor` cuando sea necesario

---

## 2. DOMAIN LAYER (Entity / Model)

### Ubicación
```
src/main/java/com/[company]/[project]/[module]/entity/
```

### Estructura de Entidades JPA

```java
package com.proyecto.espearqsoftware.websocket.entity;

import jakarta.persistence.*;
import lombok.*;
import java.time.LocalDateTime;
import java.util.UUID;

@Entity
@Table(name = "files", indexes = {
    @Index(name = "idx_user_id", columnList = "user_id"),
    @Index(name = "idx_hash", columnList = "hash")
})
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class FileEntity {

    // ============ Constants ============
    public static final int FILENAME_MAX_LENGTH = 255;
    public static final int HASH_LENGTH = 64;

    // ============ Primary Key ============
    @Id
    @Column(length = 36)
    private String id;

    // ============ Properties ============
    @Column(nullable = false, length = FILENAME_MAX_LENGTH)
    private String filename;

    @Column(name = "content_type", nullable = false)
    private String contentType;

    @Column(nullable = false)
    private Long size;

    @Column(name = "upload_date", nullable = false)
    private LocalDateTime uploadDate;

    @Column(name = "user_id", nullable = false, length = 36)
    private String userId;

    @Lob
    @Column(name = "file_data", nullable = false)
    private byte[] fileData;

    @Column(length = HASH_LENGTH)
    private String hash;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    @Builder.Default
    private FileStatus status = FileStatus.PENDING;

    // ============ Lifecycle ============
    @PrePersist
    protected void onCreate() {
        if (id == null) {
            id = UUID.randomUUID().toString();
        }
        if (uploadDate == null) {
            uploadDate = LocalDateTime.now();
        }
    }

    // ============ Business Methods ============
    public void markAsCompleted(String minioPath) {
        this.status = FileStatus.COMPLETED;
    }

    public boolean isCompleted() {
        return status == FileStatus.COMPLETED;
    }
}
```

### MongoDB Documents

```java
package com.proyecto.espearqsoftware.pipeline.entity;

import lombok.Data;
import lombok.Builder;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.mapping.Document;
import org.springframework.data.mongodb.core.index.Indexed;
import java.time.LocalDateTime;
import java.util.Map;

@Document(collection = "file_metadata")
@Data
@Builder
public class FileMetadata {

    @Id
    private String id;

    @Indexed(unique = true)
    private String fileId;

    private String filename;
    private String contentType;
    private Long size;

    @Indexed
    private String userId;

    @Indexed
    private LocalDateTime processedAt;

    private Map<String, Object> additionalMetadata;
}
```

### Constantes y Excepciones

```java
package com.proyecto.espearqsoftware.websocket.exception;

public class FileErrors {
    private FileErrors() {}

    public static final String FILE_NOT_FOUND_CODE = "FILE_001";
    public static final String FILE_NOT_FOUND_MESSAGE = "File with id %s not found";
    public static final long MAX_FILE_SIZE = 52428800L; // 50 MB
}

public class FileNotFoundException extends RuntimeException {
    private final String errorCode;

    public FileNotFoundException(String fileId) {
        super(String.format(FileErrors.FILE_NOT_FOUND_MESSAGE, fileId));
        this.errorCode = FileErrors.FILE_NOT_FOUND_CODE;
    }

    public String getErrorCode() {
        return errorCode;
    }
}
```

---

## 3. INFRASTRUCTURE LAYER (Repository / Config)

### Ubicación
```
src/main/java/com/[company]/[project]/[module]/repository/
src/main/java/com/[company]/[project]/[module]/config/
```

### Spring Data JPA Repository

```java
package com.proyecto.espearqsoftware.websocket.repository;

import com.proyecto.espearqsoftware.websocket.entity.FileEntity;
import com.proyecto.espearqsoftware.websocket.entity.FileStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;
import java.util.Optional;
import java.util.List;

@Repository
public interface FileRepository extends JpaRepository<FileEntity, String> {

    Optional<FileEntity> findByHash(String hash);

    Page<FileEntity> findByUserId(String userId, Pageable pageable);

    List<FileEntity> findByUserIdAndStatus(String userId, FileStatus status);

    @Query("SELECT f FROM FileEntity f WHERE f.userId = :userId")
    List<FileEntity> findAllByUser(String userId);

    boolean existsByHash(String hash);
}
```

### Spring Data MongoDB Repository

```java
package com.proyecto.espearqsoftware.pipeline.repository;

import com.proyecto.espearqsoftware.pipeline.entity.FileMetadata;
import org.springframework.data.mongodb.repository.MongoRepository;
import org.springframework.stereotype.Repository;
import java.util.Optional;

@Repository
public interface FileMetadataRepository extends MongoRepository<FileMetadata, String> {

    Optional<FileMetadata> findByFileId(String fileId);

    boolean existsByFileId(String fileId);
}
```

### PostgreSQL Master-Slave Configuration

```java
package com.proyecto.espearqsoftware.common.config;

import com.zaxxer.hikari.HikariDataSource;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Primary;
import org.springframework.jdbc.datasource.lookup.AbstractRoutingDataSource;
import org.springframework.transaction.support.TransactionSynchronizationManager;
import javax.sql.DataSource;
import java.util.HashMap;
import java.util.Map;

@Configuration
public class DataSourceConfig {

    @Bean
    @Primary
    @ConfigurationProperties("spring.datasource.master")
    public DataSource masterDataSource() {
        return new HikariDataSource();
    }

    @Bean
    @ConfigurationProperties("spring.datasource.slave")
    public DataSource slaveDataSource() {
        return new HikariDataSource();
    }

    @Bean
    public DataSource routingDataSource(
            @Qualifier("masterDataSource") DataSource master,
            @Qualifier("slaveDataSource") DataSource slave) {
        
        ReplicationRoutingDataSource routing = new ReplicationRoutingDataSource();
        
        Map<Object, Object> sources = new HashMap<>();
        sources.put(DataSourceType.MASTER, master);
        sources.put(DataSourceType.SLAVE, slave);
        
        routing.setTargetDataSources(sources);
        routing.setDefaultTargetDataSource(master);
        
        return routing;
    }

    static class ReplicationRoutingDataSource extends AbstractRoutingDataSource {
        @Override
        protected Object determineCurrentLookupKey() {
            return TransactionSynchronizationManager.isCurrentTransactionReadOnly() 
                ? DataSourceType.SLAVE 
                : DataSourceType.MASTER;
        }
    }

    enum DataSourceType {
        MASTER, SLAVE
    }
}
```

### RabbitMQ Configuration

```java
package com.proyecto.espearqsoftware.common.config;

import org.springframework.amqp.core.*;
import org.springframework.amqp.rabbit.connection.ConnectionFactory;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.amqp.support.converter.Jackson2JsonMessageConverter;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class RabbitMQConfig {

    public static final String FILE_EXCHANGE = "file.exchange";
    public static final String FILE_UPLOAD_QUEUE = "file.upload.queue";
    public static final String FILE_ROUTING_KEY = "file.uploaded";

    @Bean
    public TopicExchange fileExchange() {
        return new TopicExchange(FILE_EXCHANGE);
    }

    @Bean
    public Queue fileUploadQueue() {
        return QueueBuilder.durable(FILE_UPLOAD_QUEUE).build();
    }

    @Bean
    public Binding fileUploadBinding() {
        return BindingBuilder
            .bind(fileUploadQueue())
            .to(fileExchange())
            .with(FILE_ROUTING_KEY);
    }

    @Bean
    public Jackson2JsonMessageConverter messageConverter() {
        return new Jackson2JsonMessageConverter();
    }

    @Bean
    public RabbitTemplate rabbitTemplate(ConnectionFactory factory) {
        RabbitTemplate template = new RabbitTemplate(factory);
        template.setMessageConverter(messageConverter());
        return template;
    }
}
```

### MinIO Configuration

```java
package com.proyecto.espearqsoftware.common.config;

import io.minio.MinioClient;
import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
@ConfigurationProperties(prefix = "minio")
@Data
public class MinioConfig {

    private String endpoint;
    private String accessKey;
    private String secretKey;
    private String bucketName;

    @Bean
    public MinioClient minioClient() {
        return MinioClient.builder()
            .endpoint(endpoint)
            .credentials(accessKey, secretKey)
            .build();
    }
}
```

---

## 4. APPLICATION LAYER (Service / DTO)

### Ubicación
```
src/main/java/com/[company]/[project]/[module]/service/
src/main/java/com/[company]/[project]/[module]/dto/
```

### DTOs

```java
package com.proyecto.espearqsoftware.websocket.dto;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Data;
import lombok.Builder;
import org.springframework.web.multipart.MultipartFile;
import java.time.LocalDateTime;

@Data
@Builder
public class FileUploadRequest {

    @NotNull(message = "File is required")
    private MultipartFile file;

    @Size(max = 500, message = "Description max 500 chars")
    private String description;
}

@Data
@Builder
public class FileUploadResponse {
    private String fileId;
    private String filename;
    private String status;
    private LocalDateTime uploadDate;
}

@Data
@Builder
public class FileEventMessage {
    private String fileId;
    private String filename;
    private String userId;
    private LocalDateTime timestamp;
}
```

### Service Implementation

```java
package com.proyecto.espearqsoftware.websocket.service;

import com.proyecto.espearqsoftware.websocket.dto.*;
import com.proyecto.espearqsoftware.websocket.entity.FileEntity;
import com.proyecto.espearqsoftware.websocket.exception.FileNotFoundException;
import com.proyecto.espearqsoftware.websocket.repository.FileRepository;
import com.proyecto.espearqsoftware.common.config.RabbitMQConfig;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.time.LocalDateTime;
import java.util.UUID;

@Service
@RequiredArgsConstructor
@Slf4j
public class FileService {

    private final FileRepository fileRepository;
    private final RabbitTemplate rabbitTemplate;

    @Transactional
    @CacheEvict(value = "files", allEntries = true)
    public FileUploadResponse uploadFile(FileUploadRequest request, String userId) {
        validateFile(request.getFile());

        FileEntity file = FileEntity.builder()
            .id(UUID.randomUUID().toString())
            .filename(request.getFile().getOriginalFilename())
            .contentType(request.getFile().getContentType())
            .size(request.getFile().getSize())
            .userId(userId)
            .uploadDate(LocalDateTime.now())
            .build();

        FileEntity saved = fileRepository.save(file);

        publishFileEvent(saved);

        log.info("File uploaded: fileId={}, userId={}", saved.getId(), userId);

        return FileUploadResponse.builder()
            .fileId(saved.getId())
            .filename(saved.getFilename())
            .status(saved.getStatus().name())
            .uploadDate(saved.getUploadDate())
            .build();
    }

    @Transactional(readOnly = true)
    @Cacheable(value = "files", key = "#fileId")
    public FileEntity getFileById(String fileId) {
        return fileRepository.findById(fileId)
            .orElseThrow(() -> new FileNotFoundException(fileId));
    }

    @Transactional(readOnly = true)
    public Page<FileEntity> findByUser(String userId, Pageable pageable) {
        return fileRepository.findByUserId(userId, pageable);
    }

    // ============ Private Methods ============

    private void validateFile(MultipartFile file) {
        if (file == null || file.isEmpty()) {
            throw new IllegalArgumentException("File is empty");
        }
        if (file.getSize() > FileErrors.MAX_FILE_SIZE) {
            throw new IllegalArgumentException("File too large");
        }
    }

    private void publishFileEvent(FileEntity file) {
        FileEventMessage message = FileEventMessage.builder()
            .fileId(file.getId())
            .filename(file.getFilename())
            .userId(file.getUserId())
            .timestamp(LocalDateTime.now())
            .build();

        rabbitTemplate.convertAndSend(
            RabbitMQConfig.FILE_EXCHANGE,
            RabbitMQConfig.FILE_ROUTING_KEY,
            message
        );

        log.info("Published file event: fileId={}", file.getId());
    }
}
```

---

## 5. PRESENTATION LAYER (Controller)

### Ubicación
```
src/main/java/com/[company]/[project]/[module]/controller/
```

### REST Controller

```java
package com.proyecto.espearqsoftware.websocket.controller;

import com.proyecto.espearqsoftware.websocket.dto.*;
import com.proyecto.espearqsoftware.websocket.service.FileService;
import com.proyecto.espearqsoftware.common.security.UserContext;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

@RestController
@RequestMapping("/api/v1/files")
@RequiredArgsConstructor
@Slf4j
public class FileController {

    private final FileService fileService;
    private final UserContext userContext;

    @PostMapping
    @PreAuthorize("hasAnyRole('USER', 'ADMIN')")
    public ResponseEntity<FileUploadResponse> uploadFile(
            @RequestParam("file") MultipartFile file,
            @RequestParam(value = "description", required = false) String description) {

        log.info("Upload request: filename={}", file.getOriginalFilename());

        FileUploadRequest request = FileUploadRequest.builder()
            .file(file)
            .description(description)
            .build();

        String userId = userContext.getUserId();
        FileUploadResponse response = fileService.uploadFile(request, userId);

        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }

    @GetMapping("/{fileId}")
    @PreAuthorize("hasAnyRole('USER', 'ADMIN')")
    public ResponseEntity<FileEntity> getFile(@PathVariable String fileId) {
        log.info("Get file: fileId={}", fileId);

        FileEntity file = fileService.getFileById(fileId);

        return ResponseEntity.ok(file);
    }

    @GetMapping
    @PreAuthorize("hasAnyRole('USER', 'ADMIN')")
    public ResponseEntity<Page<FileEntity>> listFiles(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size) {

        String userId = userContext.getUserId();
        Pageable pageable = PageRequest.of(page, size);

        log.info("List files: userId={}, page={}", userId, page);

        Page<FileEntity> files = fileService.findByUser(userId, pageable);

        return ResponseEntity.ok(files);
    }
}
```

### Global Exception Handler

```java
package com.proyecto.espearqsoftware.common.exception;

import com.proyecto.espearqsoftware.websocket.exception.*;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ExceptionHandler;
import java.time.LocalDateTime;

@ControllerAdvice
@Slf4j
public class GlobalExceptionHandler {

    @ExceptionHandler(FileNotFoundException.class)
    public ResponseEntity<ErrorResponse> handleFileNotFound(FileNotFoundException ex) {
        log.error("File not found: {}", ex.getMessage());

        ErrorResponse error = ErrorResponse.builder()
            .timestamp(LocalDateTime.now())
            .status(HttpStatus.NOT_FOUND.value())
            .error("Not Found")
            .message(ex.getMessage())
            .build();

        return ResponseEntity.status(HttpStatus.NOT_FOUND).body(error);
    }

    @ExceptionHandler(Exception.class)
    public ResponseEntity<ErrorResponse> handleGlobalException(Exception ex) {
        log.error("Unexpected error: {}", ex.getMessage(), ex);

        ErrorResponse error = ErrorResponse.builder()
            .timestamp(LocalDateTime.now())
            .status(HttpStatus.INTERNAL_SERVER_ERROR.value())
            .error("Internal Server Error")
            .message("An unexpected error occurred")
            .build();

        return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(error);
    }
}
```

---

## 6. SECURITY

### JWT Configuration

```java
package com.proyecto.espearqsoftware.common.security;

import io.jsonwebtoken.*;
import io.jsonwebtoken.security.Keys;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import javax.crypto.SecretKey;
import java.util.Date;

@Component
@Slf4j
public class JwtUtil {

    @Value("${jwt.secret}")
    private String secret;

    @Value("${jwt.expiration-ms}")
    private Long expirationMs;

    public String generateToken(String username, String role) {
        Date now = new Date();
        Date expiry = new Date(now.getTime() + expirationMs);

        return Jwts.builder()
            .setSubject(username)
            .claim("role", role)
            .setIssuedAt(now)
            .setExpiration(expiry)
            .signWith(getSigningKey())
            .compact();
    }

    public Claims extractClaims(String token) {
        return Jwts.parserBuilder()
            .setSigningKey(getSigningKey())
            .build()
            .parseClaimsJws(token)
            .getBody();
    }

    public String extractUsername(String token) {
        return extractClaims(token).getSubject();
    }

    public boolean validateToken(String token) {
        try {
            extractClaims(token);
            return true;
        } catch (JwtException e) {
            log.error("Invalid token: {}", e.getMessage());
            return false;
        }
    }

    private SecretKey getSigningKey() {
        return Keys.hmacShaKeyFor(secret.getBytes());
    }
}
```

### User Context

```java
package com.proyecto.espearqsoftware.common.security;

import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;

@Component
public class UserContext {

    public String getUserId() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        
        if (auth == null || !auth.isAuthenticated()) {
            throw new RuntimeException("User not authenticated");
        }

        return auth.getName();
    }
}
```

---

## 7. APPLICATION.YML

```yaml
server:
  port: 8081

spring:
  application:
    name: websocket-service
  
  datasource:
    master:
      jdbc-url: jdbc:postgresql://localhost:5432/espearqsoftware_db
      username: postgres
      password: postgres
    slave:
      jdbc-url: jdbc:postgresql://localhost:5433/espearqsoftware_db
      username: postgres
      password: postgres
  
  jpa:
    hibernate:
      ddl-auto: update
    show-sql: false
  
  data:
    mongodb:
      uri: mongodb://admin:adminpass123@localhost:27017/metadata_db?replicaSet=rs0&authSource=admin
    redis:
      host: localhost
      port: 6379
      password: redis123
  
  rabbitmq:
    host: localhost
    port: 5672
    username: admin
    password: admin123

eureka:
  client:
    service-url:
      defaultZone: http://localhost:8761/eureka/

minio:
  endpoint: http://localhost:9000
  access-key: minioadmin
  secret-key: minioadmin123
  bucket-name: files

jwt:
  secret: 404E635266556A586E3272357538782F413F4428472B4B6250645367566B5970
  expiration-ms: 86400000

logging:
  level:
    root: INFO
    com.proyecto.espearqsoftware: DEBUG
```

---

## 8. OTRAS CONSIDERACIONES

### Validaciones
- Usar Bean Validation: `@NotNull`, `@NotBlank`, `@Size`, `@Email`
- Crear validadores custom cuando sea necesario

### Transacciones
- `@Transactional` en servicios
- `readOnly = true` para consultas

### Cache
- `@Cacheable` para consultas frecuentes
- `@CacheEvict` para invalidar cache

### Logging
- Usar `@Slf4j` de Lombok
- Niveles: ERROR, WARN, INFO, DEBUG

### Testing
```java
@SpringBootTest
@AutoConfigureMockMvc
class FileControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockBean
    private FileService fileService;

    @Test
    void uploadFile_Success() throws Exception {
        // test implementation
    }
}
```

### Clean Code y SOLID
- Nombres descriptivos
- Métodos pequeños (máx 20 líneas)
- Principio de responsabilidad única
- DRY y YAGNI

---

## 9. INSTRUCCIONES PARA EL ASISTENTE

Cuando generes código:

1. Sigue la arquitectura definida
2. Usa las convenciones de nomenclatura
3. Incluye todos los imports
4. Agrega anotaciones Spring apropiadas
5. Implementa manejo de errores
6. Usa Lombok (`@Data`, `@Builder`, `@RequiredArgsConstructor`, `@Slf4j`)
7. Agrega logging en puntos clave
8. Considera seguridad y performance
9. Genera código production-ready

**IMPORTANTE**: Nunca uses try-catch innecesarios. Usa excepciones custom y `@ControllerAdvice`. Genera código completo y funcional.
