package com.espearqsoftware.coreapi.presentation.controller;

import com.espearqsoftware.coreapi.application.dto.file.FileListResponse;
import com.espearqsoftware.coreapi.application.dto.file.FileUploadRequest;
import com.espearqsoftware.coreapi.application.dto.file.FileUploadResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

/**
 * Controlador REST para documentar los endpoints WebSocket en Swagger.
 * NOTA: Este controlador NO implementa operaciones reales.
 * Los endpoints WebSocket reales están en FileWebSocketController.
 */
@RestController
@RequestMapping("/api/v1/websocket-doc")
@Tag(name = "WebSocket File Operations", description = "Documentación de endpoints WebSocket para operaciones de archivos. " +
        "Conectar via WebSocket a: ws://localhost:8081/ws usando STOMP protocol.")
public class WebSocketDocController {

    // ============ WebSocket Documentation ============

    @Operation(
            summary = "📤 Upload File via WebSocket",
            description = """
                    **WebSocket Endpoint:** `/app/file/upload`
                    
                    **Destination:** `/topic/file/uploaded`
                    
                    **Protocol:** STOMP over WebSocket
                    
                    **Conexión:**
                    1. Conectar a: `ws://localhost:8081/ws`
                    2. Enviar mensaje a: `/app/file/upload`
                    3. Suscribirse a: `/topic/file/uploaded`
                    
                    **Autenticación:** JWT Token en header
                    
                    **Request Body:**
                    ```json
                    {
                      "filename": "document.pdf",
                      "contentType": "application/pdf",
                      "size": 1024000,
                      "fileData": "base64-encoded-data",
                      "description": "Optional description"
                    }
                    ```
                    
                    **Response:**
                    ```json
                    {
                      "fileId": "uuid-here",
                      "filename": "document.pdf",
                      "status": "PENDING",
                      "uploadDate": "2026-01-22T10:30:00"
                    }
                    ```
                    """,
            security = @SecurityRequirement(name = "bearerAuth")
    )
    @PostMapping("/upload-file")
    @ApiResponse(responseCode = "200", description = "Documentación de endpoint WebSocket",
            content = @Content(schema = @Schema(implementation = FileUploadResponse.class)))
    public FileUploadResponse uploadFileDoc(@RequestBody FileUploadRequest request) {
        throw new UnsupportedOperationException(
                "Este es un endpoint de documentación. Use WebSocket: /app/file/upload"
        );
    }

    @Operation(
            summary = "📋 List User Files via WebSocket",
            description = """
                    **WebSocket Endpoint:** `/app/file/list`
                    
                    **Destination:** `/user/queue/files`
                    
                    **Protocol:** STOMP over WebSocket
                    
                    **Conexión:**
                    1. Conectar a: `ws://localhost:8081/ws`
                    2. Enviar mensaje vacío a: `/app/file/list`
                    3. Suscribirse a: `/user/queue/files`
                    
                    **Autenticación:** JWT Token en header
                    
                    **Response:**
                    ```json
                    [
                      {
                        "fileId": "uuid-1",
                        "filename": "document.pdf",
                        "contentType": "application/pdf",
                        "size": 1024000,
                        "uploadDate": "2026-01-22T10:30:00",
                        "status": "COMPLETED"
                      }
                    ]
                    ```
                    """,
            security = @SecurityRequirement(name = "bearerAuth")
    )
    @GetMapping("/list-files")
    @ApiResponse(responseCode = "200", description = "Documentación de endpoint WebSocket",
            content = @Content(schema = @Schema(implementation = FileListResponse.class)))
    public List<FileListResponse> listFilesDoc() {
        throw new UnsupportedOperationException(
                "Este es un endpoint de documentación. Use WebSocket: /app/file/list"
        );
    }

    @Operation(
            summary = "📊 Get File Statistics via WebSocket",
            description = """
                    **WebSocket Endpoint:** `/app/file/stats`
                    
                    **Destination:** `/user/queue/stats`
                    
                    **Protocol:** STOMP over WebSocket
                    
                    **Conexión:**
                    1. Conectar a: `ws://localhost:8081/ws`
                    2. Enviar mensaje vacío a: `/app/file/stats`
                    3. Suscribirse a: `/user/queue/stats`
                    
                    **Autenticación:** JWT Token en header
                    
                    **Response:**
                    ```json
                    {
                      "fileCount": 15,
                      "totalSize": 25600000
                    }
                    ```
                    """,
            security = @SecurityRequirement(name = "bearerAuth")
    )
    @GetMapping("/file-stats")
    @ApiResponse(responseCode = "200", description = "Documentación de endpoint WebSocket")
    public Map<String, Object> fileStatsDoc() {
        throw new UnsupportedOperationException(
                "Este es un endpoint de documentación. Use WebSocket: /app/file/stats"
        );
    }

    @Operation(
            summary = "🔌 WebSocket Connection Info",
            description = """
                    **Información de Conexión WebSocket**
                    
                    **URL:** `ws://localhost:8081/ws`
                    
                    **Protocolo:** STOMP over SockJS
                    
                    **Autenticación:**
                    - Agregar JWT token en query param: `?token=your-jwt-token`
                    - O en header Authorization: `Bearer your-jwt-token`
                    
                    **Librerías recomendadas:**
                    - JavaScript: SockJS + StompJS
                    - Java: Spring WebSocket Client
                    - Python: websocket-client
                    
                    **Ejemplo JavaScript:**
                    ```javascript
                    const socket = new SockJS('http://localhost:8081/ws?token=' + jwtToken);
                    const stompClient = Stomp.over(socket);
                    
                    stompClient.connect({}, function(frame) {
                        console.log('Connected: ' + frame);
                        
                        // Suscribirse a respuestas
                        stompClient.subscribe('/topic/file/uploaded', function(message) {
                            console.log('File uploaded:', JSON.parse(message.body));
                        });
                        
                        // Enviar mensaje
                        stompClient.send('/app/file/upload', {}, JSON.stringify(fileData));
                    });
                    ```
                    
                    **Endpoints Disponibles:**
                    - `/app/file/upload` → Subir archivo
                    - `/app/file/list` → Listar archivos
                    - `/app/file/stats` → Estadísticas de archivos
                    
                    **Topics de Respuesta:**
                    - `/topic/file/uploaded` → Notificación de archivo subido (broadcast)
                    - `/user/queue/files` → Lista de archivos (personal)
                    - `/user/queue/stats` → Estadísticas (personal)
                    """
    )
    @GetMapping("/connection-info")
    @ApiResponse(responseCode = "200", description = "Información de conexión WebSocket")
    public Map<String, String> connectionInfo() {
        return Map.of(
                "websocketUrl", "ws://localhost:8081/ws",
                "protocol", "STOMP over SockJS",
                "authentication", "JWT Token in query param or Authorization header",
                "documentation", "Ver endpoints individuales arriba"
        );
    }
}
