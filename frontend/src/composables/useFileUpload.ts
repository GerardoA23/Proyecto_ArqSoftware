/**
 * useFileUpload Composable
 */

import type {
  FileQueueItem,
  FileUploadOptions,
  FileUploadProgress,
} from '@/types/websocket.types'
import { computed, ref, watch } from 'vue'
import { filesWebSocketService } from '@/api/websocket/files-ws.service'
import { websocketService } from '@/services/websocket.service'

export function useFileUpload () {
  const uploadQueue = ref<FileQueueItem[]>([])
  const isConnected = computed(() => websocketService.isConnected())

  /**
   * Progreso total de todos los archivos
   */
  const totalProgress = computed(() => {
    const items = uploadQueue.value
    if (items.length === 0) {
      return 0
    }

    const totalPercentage = items.reduce((sum, item) => sum + item.progress.percentage, 0)
    return Math.round(totalPercentage / items.length)
  })

  /**
   * Total de bytes subidos
   */
  const totalUploadedBytes = computed(() => {
    return uploadQueue.value.reduce((sum, item) => sum + item.progress.uploadedBytes, 0)
  })

  /**
   * Total de bytes
   */
  const totalBytes = computed(() => {
    return uploadQueue.value.reduce((sum, item) => sum + item.progress.totalBytes, 0)
  })

  /**
   * Archivos activos (uploading)
   */
  const activeUploads = computed(() => {
    return uploadQueue.value.filter(item => item.status === 'uploading').length
  })

  /**
   * Archivos completados
   */
  const completedUploads = computed(() => {
    return uploadQueue.value.filter(item => item.status === 'completed').length
  })

  /**
   * Archivos con error
   */
  const failedUploads = computed(() => {
    return uploadQueue.value.filter(item => item.status === 'error').length
  })

  /**
   * Sube un archivo usando WebSocket con chunking automático
   */
  const uploadFile = (file: File, options: FileUploadOptions = {}) => {
    const fileId = `local-${Date.now()}-${Math.random().toString(36).slice(2, 9)}`

    const metadata = {
      id: fileId,
      name: file.name,
      size: file.size,
      type: file.type,
      lastModified: file.lastModified,
      chunks: 1,
      chunkSize: file.size,
    }

    const progress: FileUploadProgress = {
      fileId,
      fileName: file.name,
      uploadedBytes: 0,
      totalBytes: file.size,
      percentage: 0,
      speed: 0,
      estimatedTime: 0,
      status: 'uploading',
    }

    uploadQueue.value.push({
      file,
      metadata,
      status: 'uploading',
      progress,
      retries: 0,
      maxRetries: options.maxRetries ?? 2,
    })

    const startTime = Date.now()
    let lastLoaded = 0
    let lastTime = startTime

    const updateProgress = (percentage: number) => {
      const item = uploadQueue.value.find(entry => entry.metadata.id === fileId)
      if (!item) {
        return
      }

      const uploadedBytes = Math.round((percentage / 100) * file.size)
      const now = Date.now()
      const timeDiff = (now - lastTime) / 1000 // segundos
      const bytesDiff = uploadedBytes - lastLoaded

      // Calcular velocidad
      const speed = timeDiff > 0 ? bytesDiff / timeDiff : 0

      // Calcular tiempo estimado
      const remainingBytes = file.size - uploadedBytes
      const estimatedTime = speed > 0 ? remainingBytes / speed : 0

      item.progress = {
        ...item.progress,
        uploadedBytes,
        percentage,
        speed,
        estimatedTime,
      }
      item.status = percentage >= 100 ? 'completed' : 'uploading'
      item.progress.status = item.status

      lastLoaded = uploadedBytes
      lastTime = now

      options.onProgress?.(item.progress)
    }

    // Usar WebSocket con chunking automático
    filesWebSocketService.uploadFile(file, {
      description: options.metadata?.description,
      onProgress: percentage => {
        updateProgress(percentage)
      },
    }).then(response => {
      const item = uploadQueue.value.find(entry => entry.metadata.id === fileId)
      if (!item) {
        return
      }

      item.status = 'completed'
      item.progress = {
        ...item.progress,
        percentage: 100,
        uploadedBytes: file.size,
        status: 'completed',
      }

      options.onComplete?.({
        fileId: response.fileId || fileId,
        fileName: response.filename || file.name,
        fileUrl: '',
        fileSize: file.size,
        uploadedAt: response.uploadDate || new Date().toISOString(),
      })
    }).catch((error: Error) => {
      const item = uploadQueue.value.find(entry => entry.metadata.id === fileId)
      if (item) {
        item.status = 'error'
        item.error = error.message
        item.progress = {
          ...item.progress,
          status: 'error',
        }
        options.onError?.(error)
      }
    })

    return fileId
  }

  const uploadMultiple = async (files: File[], options: FileUploadOptions = {}) => {
    const fileIds: string[] = []

    for (const file of files) {
      try {
        const fileId = uploadFile(file, options)
        fileIds.push(fileId)

        await new Promise<void>(resolve => {
          const checkInterval = setInterval(() => {
            const item = uploadQueue.value.find(entry => entry.metadata.id === fileId)
            if (!item || item.status === 'completed' || item.status === 'error' || item.status === 'cancelled') {
              clearInterval(checkInterval)
              setTimeout(resolve, 500)
            }
          }, 100)
        })
      } catch (error) {
        // Error handled by service
      }
    }

    return fileIds
  }

  /**
   * Cancela la subida de un archivo
   */
  const cancelUpload = (fileId: string) => {
    const item = uploadQueue.value.find(entry => entry.metadata.id === fileId)
    if (item) {
      item.status = 'cancelled'
      item.progress = {
        ...item.progress,
        status: 'cancelled',
      }
    }
  }

  /**
   * Obtiene el progreso de un archivo
   */
  const getProgress = (fileId: string) => {
    return uploadQueue.value.find(item => item.metadata.id === fileId)?.progress
  }

  /**
   * Limpia archivos completados
   */
  const clearCompleted = () => {
    uploadQueue.value = uploadQueue.value.filter(item => item.status !== 'completed')
  }

  // Reconectar automáticamente si se pierde la conexión durante uploads
  watch(isConnected, (connected, wasConnected) => {
    if (!connected && wasConnected) {
      // Connection lost during uploads
    }
  })

  return {
    // Estado
    uploadQueue,
    isConnected,
    totalProgress,
    totalUploadedBytes,
    totalBytes,
    activeUploads,
    completedUploads,
    failedUploads,

    // Métodos
    uploadFile,
    uploadMultiple,
    cancelUpload,
    getProgress,
    clearCompleted,
  }
}
