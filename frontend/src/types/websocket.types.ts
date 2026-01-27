/**
 * WebSocket Types
 * Tipos para la comunicación WebSocket
 */

/**
 * Estados de conexión WebSocket
 */
export enum WebSocketStatus {
  CONNECTING = 'connecting',
  CONNECTED = 'connected',
  DISCONNECTING = 'disconnecting',
  DISCONNECTED = 'disconnected',
  RECONNECTING = 'reconnecting',
  ERROR = 'error',
}

/**
 * Tipos de mensajes WebSocket
 */
export enum MessageType {
  // Control
  PING = 'ping',
  PONG = 'pong',
  AUTH = 'auth',
  AUTH_SUCCESS = 'auth_success',
  AUTH_ERROR = 'auth_error',
  ERROR = 'error',

  // File Upload
  FILE_UPLOAD_START = 'file_upload_start',
  FILE_UPLOAD_CHUNK = 'file_upload_chunk',
  FILE_UPLOAD_COMPLETE = 'file_upload_complete',
  FILE_UPLOAD_ERROR = 'file_upload_error',
  FILE_UPLOAD_PROGRESS = 'file_upload_progress',
  FILE_UPLOAD_CANCEL = 'file_upload_cancel',

  // Notifications
  NOTIFICATION = 'notification',
}

/**
 * Mensaje WebSocket base
 */
export interface WebSocketMessage<T = any> {
  type: MessageType
  data: T
  timestamp: number
  requestId?: string
}

/**
 * Metadata de archivo para upload
 */
export interface FileMetadata {
  id: string
  name: string
  size: number
  type: string
  lastModified: number
  chunks: number
  chunkSize: number
}

/**
 * Información de chunk de archivo
 */
export interface FileChunk {
  fileId: string
  chunkIndex: number
  totalChunks: number
  data: ArrayBuffer
}

/**
 * Progreso de upload de archivo
 */
export interface FileUploadProgress {
  fileId: string
  fileName: string
  uploadedBytes: number
  totalBytes: number
  percentage: number
  speed: number // bytes por segundo
  estimatedTime: number // segundos restantes
  status: 'uploading' | 'completed' | 'error' | 'cancelled'
}

/**
 * Resultado de upload de archivo
 */
export interface FileUploadResult {
  fileId: string
  fileName: string
  fileUrl: string
  fileSize: number
  uploadedAt: string
}

/**
 * Opciones de configuración WebSocket
 */
export interface WebSocketConfig {
  url: string
  reconnect?: boolean
  reconnectInterval?: number
  reconnectMaxAttempts?: number
  heartbeatInterval?: number
  chunkSize?: number // Tamaño de chunk para archivos (default: 64KB)
  maxConcurrentUploads?: number
}

/**
 * Eventos de WebSocket
 */
export interface WebSocketEvents {
  onOpen?: () => void
  onClose?: (event: CloseEvent) => void
  onError?: (error: Event) => void
  onMessage?: (message: WebSocketMessage) => void
  onReconnecting?: (attempt: number) => void
  onReconnected?: () => void
}

/**
 * Estado de archivo en cola
 */
export interface FileQueueItem {
  file: File
  metadata: FileMetadata
  status: 'pending' | 'uploading' | 'completed' | 'error' | 'cancelled'
  progress: FileUploadProgress
  error?: string
  retries: number
  maxRetries: number
}

/**
 * Opciones para subida de archivo
 */
export interface FileUploadOptions {
  onProgress?: (progress: FileUploadProgress) => void
  onComplete?: (result: FileUploadResult) => void
  onError?: (error: Error) => void
  metadata?: Record<string, any>
  priority?: number
  maxRetries?: number
}
