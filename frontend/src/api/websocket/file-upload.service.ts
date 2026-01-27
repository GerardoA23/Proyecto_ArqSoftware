/**
 * File Upload Service via WebSocket
 */

import {
  type FileChunk,
  type FileMetadata,
  type FileQueueItem,
  type FileUploadOptions,
  type FileUploadProgress,
  type FileUploadResult,
  MessageType,
  type WebSocketMessage,
} from '@/types/websocket.types'
import { wsClient } from './client'

export class FileUploadService {
  private uploadQueue: Map<string, FileQueueItem> = new Map()
  private activeUploads = 0
  private maxConcurrentUploads = 3
  private chunkSize = 64 * 1024 // 64KB
  private eventHandlers: Map<string, Function> = new Map()

  constructor (maxConcurrentUploads = 3, chunkSize = 64 * 1024) {
    this.maxConcurrentUploads = maxConcurrentUploads
    this.chunkSize = chunkSize
    this.setupMessageHandler()
  }

  /**
   * Agrega un archivo a la cola de subida
   */
  uploadFile (file: File, options: FileUploadOptions = {}): string {
    const fileId = this.generateFileId(file)
    const metadata = this.createFileMetadata(file, fileId)

    const queueItem: FileQueueItem = {
      file,
      metadata,
      status: 'pending',
      progress: this.createInitialProgress(fileId, file.name, file.size),
      retries: 0,
      maxRetries: options.maxRetries || 3,
    }

    this.uploadQueue.set(fileId, queueItem)

    // Guardar callbacks
    if (options.onProgress) {
      this.eventHandlers.set(`progress:${fileId}`, options.onProgress)
    }
    if (options.onComplete) {
      this.eventHandlers.set(`complete:${fileId}`, options.onComplete)
    }
    if (options.onError) {
      this.eventHandlers.set(`error:${fileId}`, options.onError)
    }

    // Procesar la cola
    this.processQueue()

    return fileId
  }

  /**
   * Sube múltiples archivos
   */
  uploadMultiple (files: File[], options: FileUploadOptions = {}): string[] {
    return files.map(file => this.uploadFile(file, options))
  }

  /**
   * Cancela la subida de un archivo
   */
  cancelUpload (fileId: string) {
    const item = this.uploadQueue.get(fileId)
    if (!item) {
      return
    }

    item.status = 'cancelled'
    item.progress.status = 'cancelled'

    // Notificar al servidor
    wsClient.send(MessageType.FILE_UPLOAD_CANCEL, { fileId })

    // Actualizar progreso
    this.emit(`progress:${fileId}`, item.progress)

    // Limpiar
    this.uploadQueue.delete(fileId)
    this.activeUploads--

    // Procesar siguiente en cola
    this.processQueue()
  }

  /**
   * Obtiene el progreso de un archivo
   */
  getProgress (fileId: string): FileUploadProgress | null {
    const item = this.uploadQueue.get(fileId)
    return item ? item.progress : null
  }

  /**
   * Obtiene todos los archivos en cola
   */
  getQueue (): FileQueueItem[] {
    return Array.from(this.uploadQueue.values())
  }

  /**
   * Limpia la cola de archivos completados
   */
  clearCompleted () {
    for (const [fileId, item] of this.uploadQueue.entries()) {
      if (item.status === 'completed') {
        this.uploadQueue.delete(fileId)
      }
    }
  }

  /**
   * Procesa la cola de archivos pendientes
   */
  private processQueue () {
    if (this.activeUploads >= this.maxConcurrentUploads) {
      return
    }

    // Buscar archivo pendiente
    for (const [fileId, item] of this.uploadQueue.entries()) {
      if (item.status === 'pending' && this.activeUploads < this.maxConcurrentUploads) {
        this.startUpload(fileId, item)
        break
      }
    }
  }

  /**
   * Inicia la subida de un archivo
   */
  private async startUpload (fileId: string, item: FileQueueItem) {
    this.activeUploads++
    item.status = 'uploading'
    item.progress.status = 'uploading'

    try {
      // Enviar metadata del archivo
      const metadataMessage = {
        ...item.metadata,
        chunkSize: this.chunkSize,
      }

      wsClient.send(MessageType.FILE_UPLOAD_START, metadataMessage, fileId)

      await this.waitForStart(fileId)

      await this.uploadChunks(fileId, item)
    } catch (error) {
      this.handleUploadError(fileId, item, error as Error)
    }
  }

  /**
   * Sube los chunks de un archivo
   */
  private async uploadChunks (fileId: string, item: FileQueueItem) {
    const file = item.file
    const totalChunks = Math.ceil(file.size / this.chunkSize)
    const startTime = Date.now()
    let uploadedBytes = 0

    for (let chunkIndex = 0; chunkIndex < totalChunks; chunkIndex++) {
      // Verificar si fue cancelado
      if (item.status === 'cancelled') {
        return
      }

      // Leer chunk
      const start = chunkIndex * this.chunkSize
      const end = Math.min(start + this.chunkSize, file.size)
      const chunkBlob = file.slice(start, end)
      const chunkData = await this.blobToArrayBuffer(chunkBlob)

      // Enviar metadata del chunk (JSON)
      const chunkMetadata: Omit<FileChunk, 'data'> = {
        fileId,
        chunkIndex,
        totalChunks,
      }
      wsClient.send(MessageType.FILE_UPLOAD_CHUNK, chunkMetadata, `${fileId}_${chunkIndex}`)

      // Enviar datos binarios del chunk
      wsClient.sendBinary(chunkData)

      // Actualizar progreso
      uploadedBytes += chunkData.byteLength
      const elapsedTime = (Date.now() - startTime) / 1000 // segundos
      const speed = uploadedBytes / elapsedTime
      const remainingBytes = file.size - uploadedBytes
      const estimatedTime = remainingBytes / speed

      item.progress = {
        fileId,
        fileName: file.name,
        uploadedBytes,
        totalBytes: file.size,
        percentage: Math.round((uploadedBytes / file.size) * 100),
        speed,
        estimatedTime,
        status: 'uploading',
      }

      this.emit(`progress:${fileId}`, item.progress)

      await this.delay(10)
    }

    wsClient.send(MessageType.FILE_UPLOAD_COMPLETE, { fileId }, fileId)
  }

  /**
   * Maneja errores de subida
   */
  private handleUploadError (fileId: string, item: FileQueueItem, error: Error) {
    item.retries++

    if (item.retries < item.maxRetries) {
      // Reintentar
      item.status = 'pending'
      this.activeUploads--
      this.processQueue()
    } else {
      item.status = 'error'
      item.progress.status = 'error'
      item.error = error.message

      this.emit(`error:${fileId}`, error)
      this.emit(`progress:${fileId}`, item.progress)

      this.activeUploads--
      this.processQueue()
    }
  }

  /**
   * Configura el manejador de mensajes WebSocket
   */
  private setupMessageHandler () {
    wsClient.on('onMessage', (message: WebSocketMessage) => {
      const { type, data } = message

      switch (type) {
        case MessageType.FILE_UPLOAD_PROGRESS: {
          this.handleProgressMessage(data)
          break
        }
        case MessageType.FILE_UPLOAD_COMPLETE: {
          this.handleCompleteMessage(data)
          break
        }
        case MessageType.FILE_UPLOAD_ERROR: {
          this.handleErrorMessage(data)
          break
        }
      }
    })
  }

  /**
   * Maneja mensaje de progreso del servidor
   */
  private handleProgressMessage (data: any) {
    const { fileId, progress } = data
    const item = this.uploadQueue.get(fileId)

    if (item) {
      item.progress = { ...item.progress, ...progress }
      this.emit(`progress:${fileId}`, item.progress)
    }
  }

  /**
   * Maneja mensaje de completado
   */
  private handleCompleteMessage (data: FileUploadResult) {
    const { fileId } = data
    const item = this.uploadQueue.get(fileId)

    if (item) {
      item.status = 'completed'
      item.progress.status = 'completed'
      item.progress.percentage = 100

      this.emit(`complete:${fileId}`, data)
      this.emit(`progress:${fileId}`, item.progress)

      this.activeUploads--
      this.processQueue()
    }
  }

  /**
   * Maneja mensaje de error
   */
  private handleErrorMessage (data: any) {
    const { fileId, error } = data
    const item = this.uploadQueue.get(fileId)

    if (item) {
      this.handleUploadError(fileId, item, new Error(error))
    }
  }

  /**
   * Genera un ID único para el archivo
   */
  private generateFileId (file: File): string {
    return `${Date.now()}_${file.name}_${file.size}`
  }

  /**
   * Crea metadata del archivo
   */
  private createFileMetadata (file: File, fileId: string): FileMetadata {
    return {
      id: fileId,
      name: file.name,
      size: file.size,
      type: file.type,
      lastModified: file.lastModified,
      chunks: Math.ceil(file.size / this.chunkSize),
      chunkSize: this.chunkSize,
    }
  }

  /**
   * Crea el progreso inicial
   */
  private createInitialProgress (fileId: string, fileName: string, totalBytes: number): FileUploadProgress {
    return {
      fileId,
      fileName,
      uploadedBytes: 0,
      totalBytes,
      percentage: 0,
      speed: 0,
      estimatedTime: 0,
      status: 'uploading',
    }
  }

  /**
   * Convierte Blob a ArrayBuffer
   */
  private blobToArrayBuffer (blob: Blob): Promise<ArrayBuffer> {
    return blob.arrayBuffer()
  }

  /**
   * Espera confirmación de inicio
   */
  private waitForStart (_fileId: string): Promise<void> {
    return new Promise(resolve => {
      setTimeout(resolve, 100)
    })
  }

  /**
   * Pausa la ejecución
   */
  private delay (ms: number): Promise<void> {
    return new Promise(resolve => setTimeout(resolve, ms))
  }

  /**
   * Emite un evento local
   */
  private emit (event: string, ...args: any[]) {
    const handler = this.eventHandlers.get(event)
    if (handler) {
      handler(...args)
    }
  }
}

// Instancia singleton
export const fileUploadService = new FileUploadService()
