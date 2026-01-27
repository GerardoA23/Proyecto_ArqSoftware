/**
 * Files WebSocket Service
 */

import type { FileInfo, FileStats } from '@/types/file.types'
import { websocketService } from '@/services/websocket.service'
import { FileStatus } from '@/types/file.types'

const MAX_FILE_SIZE = 30 * 1024 * 1024 // 30 MB

function mapBackendFileToFileInfo (backendFile: any): FileInfo {
  return {
    id: backendFile.fileId || backendFile.id || '',
    name: backendFile.filename || backendFile.name || '',
    originalName: backendFile.filename || backendFile.originalName || backendFile.name || '',
    mimeType: backendFile.contentType || backendFile.mimeType || 'application/octet-stream',
    size: backendFile.size || 0,
    path: backendFile.path || '',
    url: backendFile.url || `/api/files/${backendFile.fileId || backendFile.id}`,
    thumbnailUrl: backendFile.thumbnailUrl,
    metadata: {
      ...(backendFile.metadata || {}),
      hash: backendFile.hash || backendFile.metadata?.hash || undefined, // Agregar hash al metadata
    },
    uploadedBy: backendFile.uploadedBy || 'unknown',
    uploadedAt: backendFile.uploadDate || backendFile.uploadedAt || new Date().toISOString(),
    updatedAt: backendFile.updatedAt,
    status: mapBackendStatus(backendFile.status),
    category: backendFile.category,
    tags: backendFile.tags || [],
    description: backendFile.description || '',
  }
}

/**
 * Mapear estado del backend al FileStatus del frontend
 */
function mapBackendStatus(backendStatus: string): FileStatus {
  const statusMap: Record<string, FileStatus> = {
    'PENDING': FileStatus.PROCESSING,
    'UPLOADED': FileStatus.AVAILABLE,
    'AVAILABLE': FileStatus.AVAILABLE,
    'COMPLETED': FileStatus.AVAILABLE,
    'PROCESSING': FileStatus.PROCESSING,
    'ERROR': FileStatus.ERROR,
    'FAILED': FileStatus.ERROR,
    'DELETED': FileStatus.DELETED,
  }
  return statusMap[backendStatus?.toUpperCase()] || FileStatus.PROCESSING
}

export interface FileUploadWsRequest {
  filename: string
  contentType: string
  fileDataBase64: string // Base64 encoded (nombre exacto del backend)
  description?: string
}

export interface FileUploadWsResponse {
  fileId: string
  filename: string
  status: string
  uploadDate: string
  message?: string
}

export interface FileListWsResponse {
  files: FileInfo[]
  total: number
}

export interface FileStatsWsResponse extends FileStats {}

export interface FileShareWsRequest {
  fileId: string
  recipientUsernames: string[]
  message?: string
}

export interface FileShareWsResponse {
  fileId: string
  filename: string
  sharedBy: string
  sharedWith: string[]
  message?: string
  sharedAt: string
  success: boolean
  errorMessage?: string
}

export interface FileSharedNotification {
  fileId: string
  filename: string
  contentType: string
  size: number
  sharedBy: string
  sharedByEmail: string
  message?: string
  sharedAt: string
  category?: string
}

class FilesWebSocketService {
  async uploadFile (
    file: File,
    options: {
      description?: string
      onProgress?: (progress: number) => void
    } = {},
  ): Promise<FileUploadWsResponse> {
    // Validar tamaño del archivo
    if (file.size > MAX_FILE_SIZE) {
      throw new Error(
        `Archivo demasiado grande para WebSocket (${this.formatBytes(file.size)}). ` +
        `Máximo: ${this.formatBytes(MAX_FILE_SIZE)}. ` +
        `Archivos mayores requieren endpoint HTTP.`
      )
    }

    // Convertir archivo a Base64 (igual que el ejemplo HTML)
    const fileDataBase64 = await this.fileToBase64(file)

    // Crear request exactamente como el ejemplo HTML
    const request: FileUploadWsRequest = {
      filename: file.name,
      contentType: file.type || 'application/octet-stream',
      fileDataBase64,
      description: options.description,
    }

    options.onProgress?.(50)

    // Suscribirse al topic de respuesta antes de enviar
    return new Promise((resolve, reject) => {
      const timeoutId = setTimeout(() => {
        websocketService.unsubscribe('/topic/file/uploaded')
        reject(new Error('Timeout esperando respuesta de subida'))
      }, 60_000)

      // Suscribirse a las notificaciones de archivos subidos
      websocketService.subscribe('/topic/file/uploaded', (response: FileUploadWsResponse) => {
        clearTimeout(timeoutId)
        websocketService.unsubscribe('/topic/file/uploaded')
        options.onProgress?.(100)
        resolve(response)
      })

      // Enviar el archivo
      try {
        websocketService.send('/app/file/upload', request)
        options.onProgress?.(75)
      } catch (error) {
        clearTimeout(timeoutId)
        websocketService.unsubscribe('/topic/file/uploaded')
        reject(error)
      }
    })
  }

  /**
   * Formatear bytes a formato legible
   */
  private formatBytes(bytes: number): string {
    if (bytes === 0) return '0 B'
    const k = 1024
    const sizes = ['B', 'KB', 'MB']
    const i = Math.floor(Math.log(bytes) / Math.log(k))
    return `${(bytes / Math.pow(k, i)).toFixed(2)} ${sizes[i]}`
  }

  /**
   * Listar archivos del usuario vía WebSocket
   */
  async listFiles (): Promise<FileInfo[]> {
    return new Promise((resolve, reject) => {
      // Verificar si WebSocket está conectado
      if (!websocketService.isConnected()) {
        reject(new Error('WebSocket no conectado. Recarga la página para reconectar.'))
        return
      }

      const timeoutId = setTimeout(() => {
        websocketService.unsubscribe('/user/queue/files')
        console.error('WebSocket timeout después de 30 segundos')
        reject(new Error('Timeout obteniendo archivos. Por favor, recarga la página.'))
      }, 30_000) // 30 segundos

      // Suscribirse a la cola personal de respuestas
      websocketService.subscribe('/user/queue/files', (response: any) => {
        clearTimeout(timeoutId)
        websocketService.unsubscribe('/user/queue/files')

        // El backend puede enviar un objeto con propiedad 'files' o directamente el array
        const backendFiles = Array.isArray(response) ? response : (response.files || response.data || [])

        // Mapear archivos del backend al formato del frontend
        const files = backendFiles.map((file: any) => mapBackendFileToFileInfo(file))

        resolve(files as FileInfo[])
      })

      // Enviar solicitud (sin body)
      try {
        websocketService.send('/app/file/list', {})
      } catch (error) {
        clearTimeout(timeoutId)
        websocketService.unsubscribe('/user/queue/files')
        reject(new Error('Error de conexión. Por favor, recarga la página.'))
      }
    })
  }

  /**
   * Obtener estadísticas de archivos vía WebSocket
   */
  async getStats (): Promise<FileStats> {
    return new Promise((resolve, reject) => {
      const timeoutId = setTimeout(() => {
        websocketService.unsubscribe('/user/queue/stats')
        reject(new Error('Timeout esperando estadísticas'))
      }, 15_000)

      // Suscribirse a la cola personal de respuestas
      websocketService.subscribe('/user/queue/stats', (response: any) => {

        clearTimeout(timeoutId)
        websocketService.unsubscribe('/user/queue/stats')

        // Mapear byStatus del backend (completed, pending, failed) al frontend (available, processing, error)
        if (response.byStatus) {
          const mappedByStatus: Record<string, number> = {}
          for (const [key, value] of Object.entries(response.byStatus)) {
            const statusKey = key.toLowerCase()
            if (statusKey === 'completed') {
              mappedByStatus.available = value as number
            } else if (statusKey === 'pending' || statusKey === 'processing') {
              mappedByStatus.processing = (mappedByStatus.processing || 0) + (value as number)
            } else if (statusKey === 'failed') {
              mappedByStatus.error = value as number
            } else {
              mappedByStatus[statusKey] = value as number
            }
          }
          response.byStatus = mappedByStatus
        }

        resolve(response as FileStats)
      })

      // Enviar solicitud (sin body)
      try {
        websocketService.send('/app/file/stats', {})
      } catch (error) {
        clearTimeout(timeoutId)
        websocketService.unsubscribe('/user/queue/stats')
        reject(error)
      }
    })
  }

  /**
   * Suscribirse a notificaciones de archivos subidos
   */
  subscribeToUploads (callback: (file: FileUploadWsResponse) => void): string | null {
    return websocketService.subscribe('/topic/file/uploaded', callback)
  }

  /**
   * Desuscribirse de notificaciones
   */
  unsubscribeFromUploads (): void {
    websocketService.unsubscribe('/topic/file/uploaded')
  }

  /**
   * Compartir archivo con otros usuarios
   */
  async shareFile (
    fileId: string,
    recipientUsernames: string[],
    message?: string,
  ): Promise<FileShareWsResponse> {
    const request: FileShareWsRequest = {
      fileId,
      recipientUsernames,
      message,
    }

    return new Promise((resolve, reject) => {
      const timeoutId = setTimeout(() => {
        websocketService.unsubscribe('/user/queue/share-result')
        reject(new Error('Timeout esperando respuesta de compartir archivo'))
      }, 30_000)

      // Suscribirse a la respuesta
      websocketService.subscribe('/user/queue/share-result', (response: FileShareWsResponse) => {
        clearTimeout(timeoutId)
        websocketService.unsubscribe('/user/queue/share-result')
        
        if (response.success) {
          resolve(response)
        } else {
          reject(new Error(response.errorMessage || 'Error compartiendo archivo'))
        }
      })

      // Enviar solicitud
      try {
        websocketService.send('/app/file/share', request)
      } catch (error) {
        clearTimeout(timeoutId)
        websocketService.unsubscribe('/user/queue/share-result')
        reject(error)
      }
    })
  }

  /**
   * Suscribirse a notificaciones de archivos compartidos conmigo
   */
  subscribeToSharedFiles (callback: (notification: FileSharedNotification) => void): string | null {
    const subscriptionId = websocketService.subscribe('/user/queue/shared-files', (data: any) => {
      callback(data)
    })
    return subscriptionId
  }

  /**
   * Desuscribirse de notificaciones de archivos compartidos
   */
  unsubscribeFromSharedFiles (): void {
    websocketService.unsubscribe('/user/queue/shared-files')
  }

  /**
   * Helper: Convertir File a Base64
   */
  private fileToBase64 (file: File): Promise<string> {
    return new Promise((resolve, reject) => {
      const reader = new FileReader()

      reader.onload = () => {
        const base64 = reader.result as string

        const parts = base64.split(',')
        const base64Data = parts.length > 1 ? parts[1] : base64

        if (!base64Data) {
          reject(new Error('Error al convertir archivo a Base64'))
          return
        }

        resolve(base64Data)
      }

      reader.onerror = error => {
        reject(error)
      }

      reader.readAsDataURL(file)
    })
  }
}

// Export singleton
export const filesWebSocketService = new FilesWebSocketService()
