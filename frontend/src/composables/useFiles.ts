/**
 * useFiles Composable
 */

import { computed, ref } from 'vue'
import { filesService } from '@/api/rest/files.service'
import { filesWebSocketService } from '@/api/websocket/files-ws.service'
import { websocketService } from '@/services/websocket.service'
import { useAuthStore } from '@/stores/auth.store'
import {
  type FileInfo,
  type FileStats,
  FileStatus,
  type ListFilesOptions,
} from '@/types/file.types'
import { useNotifications } from './useNotifications'

export function useFiles (options: { useWebSocket?: boolean } = {}) {
  const { success, error: showError } = useNotifications()
  const authStore = useAuthStore()
  const useWebSocketTransport = ref(options.useWebSocket ?? false)

  // Estado reactivo del WebSocket - verificar estado real del servicio
  const wsConnected = computed(() => websocketService.isConnected())

  // Estado
  const files = ref<FileInfo[]>([])
  const currentFile = ref<FileInfo | null>(null)
  const stats = ref<FileStats | null>(null)
  const loading = ref(false)
  const error = ref<string | null>(null)

  // Paginación
  const currentPage = ref(1)
  const pageSize = ref(20)
  const totalFiles = ref(0)
  const totalPages = ref(0)
  const hasNext = ref(false)
  const hasPrev = ref(false)

  // Computed
  const isEmpty = computed(() => files.value.length === 0)
  const hasFiles = computed(() => files.value.length > 0)

  /**
   * Listar archivos
   */
  async function list (options: ListFilesOptions = {}) {
    loading.value = true
    error.value = null

    try {
      // Verificar conexión WebSocket
      if (!wsConnected.value) {
        const errorMsg = 'WebSocket no conectado. Por favor, recarga la página para reconectar.'
        error.value = errorMsg
        files.value = []
        currentPage.value = 1
        totalFiles.value = 0
        totalPages.value = 0
        hasNext.value = false
        hasPrev.value = false
        loading.value = false
        return {
          data: [],
          pagination: {
            page: 1,
            limit: pageSize.value,
            total: 0,
            totalPages: 0,
            hasNext: false,
            hasPrev: false,
          },
        }
      }

      let response = await filesWebSocketService.listFiles()

      // Aplicar filtros del lado del cliente
      if (options.filters) {
        response = response.filter(file => {
          // Filtro por búsqueda de nombre
          if (options.filters?.search) {
            const searchLower = options.filters.search.toLowerCase()
            const matchesName = file.name.toLowerCase().includes(searchLower)
            if (!matchesName) {
              return false
            }
          }

          // Filtro por estado
          if (options.filters?.status) {
            if (file.status !== options.filters.status) return false
          }

          // Filtro por categoría (basado en mimeType)
          if (options.filters?.category) {
            const category = getCategoryFromMimeType(file.mimeType)
            if (category !== options.filters.category) return false
          }

          return true
        })
      }

      // Aplicar paginación manualmente (ya que WebSocket devuelve todos)
      const limit = options.limit || pageSize.value
      const page = options.page || currentPage.value
      const startIndex = (page - 1) * limit
      const endIndex = startIndex + limit

      files.value = response.slice(startIndex, endIndex)
      currentPage.value = page
      totalFiles.value = response.length
      totalPages.value = Math.ceil(response.length / limit)
      hasNext.value = endIndex < response.length
      hasPrev.value = page > 1

      return {
        data: files.value,
        pagination: {
          page: currentPage.value,
          limit,
          total: totalFiles.value,
          totalPages: totalPages.value,
          hasNext: hasNext.value,
          hasPrev: hasPrev.value,
        },
      }
    } catch (error_: any) {
      const errorMessage = error_.message || 'Error al cargar archivos'
      error.value = errorMessage
      files.value = []
      return {
        data: [],
        pagination: {
          page: 1,
          limit: pageSize.value,
          total: 0,
          totalPages: 0,
          hasNext: false,
          hasPrev: false,
        },
      }
    } finally {
      loading.value = false
    }
  }

  /**
   * Helper: Obtener categoría desde mimeType
   */
  function getCategoryFromMimeType (mimeType: string): string {
    if (!mimeType) return 'Otros'

    if (mimeType.startsWith('image/')) return 'Imágenes'
    if (mimeType.startsWith('video/')) return 'Videos'
    if (mimeType.startsWith('audio/')) return 'Audio'
    if (mimeType.includes('pdf') ||
        mimeType.includes('word') ||
        mimeType.includes('document') ||
        mimeType.includes('text') ||
        mimeType.includes('excel') ||
        mimeType.includes('spreadsheet') ||
        mimeType.includes('presentation')) {
      return 'Documentos'
    }
    if (mimeType.includes('zip') || 
        mimeType.includes('rar') || 
        mimeType.includes('tar') ||
        mimeType.includes('compressed')) {
      return 'Archivos'
    }
    
    return 'Otros'
  }

  /**
   * Obtener archivo por ID
   */
  async function getById (fileId: string) {
    loading.value = true
    error.value = null

    try {
      const file = await filesService.getById(fileId)
      currentFile.value = file
      return file
    } catch (error_: any) {
      error.value = error_.message || 'Error al cargar archivo'
      showError(error.value || 'Error al cargar archivo', 'Error')
      throw error_
    } finally {
      loading.value = false
    }
  }

  /**
   * Conectar WebSocket (si se va a usar)
   */
  async function connectWebSocket () {
    if (websocketService.isConnected()) {
      return
    }

    try {
      await websocketService.connect(authStore.token || undefined)
    } catch (error_) {
      throw error_
    }
  }

  /**
   * Desconectar WebSocket
   */
  async function disconnectWebSocket () {
    await websocketService.disconnect()
  }

  /**
   * Subir archivo (HTTP o WebSocket según configuración)
   */
  async function upload (
    file: File,
    options: {
      category?: string
      tags?: string[]
      description?: string
      onProgress?: (progress: number) => void
      forceHttp?: boolean
    } = {},
  ) {
    loading.value = true
    error.value = null

    try {
      let uploadedFile: any

      // Decidir si usar WebSocket o HTTP
      const shouldUseWs = useWebSocketTransport.value && wsConnected.value && !options.forceHttp

      if (shouldUseWs) {
        const wsResponse = await filesWebSocketService.uploadFile(file, options)

        uploadedFile = {
          id: wsResponse.fileId,
          name: wsResponse.filename,
          status: wsResponse.status,
          uploadedAt: wsResponse.uploadDate,
        }

        success(`${file.name} subido correctamente vía WebSocket`, 'Archivo Subido')
      } else {
        uploadedFile = await filesService.upload(file, options)
        success(`${file.name} subido correctamente`, 'Archivo Subido')
      }

      // Agregar a la lista local (al inicio)
      if (uploadedFile) {
        files.value.unshift(uploadedFile as FileInfo)
      }

      return uploadedFile
    } catch (error_: any) {
      error.value = error_.message || 'Error al subir archivo'
      showError(error.value || 'Error al subir archivo', 'Error de Subida')
      throw error_
    } finally {
      loading.value = false
    }
  }

  /**
   * Descargar archivo
   */
  async function download (fileId: string, filename?: string) {
    loading.value = true
    error.value = null

    try {
      await filesService.download(fileId, filename)
      success('Archivo descargado', 'Descarga Completa')
    } catch (error_: any) {
      error.value = error_.message || 'Error al descargar archivo'
      showError(error.value || 'Error al descargar archivo', 'Error de Descarga')
      throw error_
    } finally {
      loading.value = false
    }
  }

  /**
   * Eliminar archivo
   */
  async function deleteFile (fileId: string) {
    loading.value = true
    error.value = null

    try {
      await filesService.delete(fileId)
      files.value = files.value.filter(f => f.id !== fileId)
      success('Archivo eliminado', 'Eliminado')
      return true
    } catch (error_: any) {
      error.value = error_.message || 'Error al eliminar archivo'
      showError(error.value || 'Error al eliminar archivo', 'Error')
      throw error_
    } finally {
      loading.value = false
    }
  }

  /**
   * Actualizar metadata
   */
  async function updateMetadata (
    fileId: string,
    metadata: {
      name?: string
      category?: string
      tags?: string[]
      description?: string
    },
  ) {
    loading.value = true
    error.value = null

    try {
      const updatedFile = await filesService.updateMetadata(fileId, metadata)
      const index = files.value.findIndex(f => f.id === fileId)
      if (index !== -1) {
        files.value[index] = updatedFile
      }
      if (currentFile.value?.id === fileId) {
        currentFile.value = updatedFile
      }
      success('Archivo actualizado', 'Actualizado')
      return updatedFile
    } catch (error_: any) {
      error.value = error_.message || 'Error al actualizar archivo'
      showError(error.value || 'Error al actualizar archivo', 'Error')
      throw error_
    } finally {
      loading.value = false
    }
  }

  /**
   * Buscar archivos
   */
  async function search (query: string) {
    loading.value = true
    error.value = null

    try {
      const response = await filesService.search(query, {
        page: 1,
        limit: pageSize.value,
      })

      files.value = response.data
      currentPage.value = response.pagination.page
      totalFiles.value = response.pagination.total
      totalPages.value = response.pagination.totalPages
      hasNext.value = response.pagination.hasNext
      hasPrev.value = response.pagination.hasPrev

      return response
    } catch (error_: any) {
      error.value = error_.message || 'Error al buscar archivos'
      showError(error.value || 'Error al buscar archivos', 'Error')
      throw error_
    } finally {
      loading.value = false
    }
  }

  /**
   * Obtener estadísticas
   */
  async function loadStats () {
    loading.value = true
    error.value = null

    try {
      if (!wsConnected.value) {
        stats.value = {
          totalFiles: 0,
          totalSize: 0,
          byMimeType: {},
          byStatus: {
            [FileStatus.UPLOADING]: 0,
            [FileStatus.PROCESSING]: 0,
            [FileStatus.AVAILABLE]: 0,
            [FileStatus.ERROR]: 0,
            [FileStatus.DELETED]: 0,
          },
          byCategory: {},
          recentUploads: 0,
        }
        return stats.value
      }

      stats.value = await filesWebSocketService.getStats()

      return stats.value
    } catch (error_: any) {
      error.value = error_.message || 'Error al cargar estadísticas'
      showError(error.value || 'Error al cargar estadísticas', 'Error')
      throw error_
    } finally {
      loading.value = false
    }
  }

  /**
   * Alternar entre HTTP y WebSocket
   */
  function toggleTransportMode (useWs: boolean) {
    useWebSocketTransport.value = useWs
  }

  /**
   * Ir a la siguiente página
   */
  async function nextPage (options: ListFilesOptions = {}) {
    if (hasNext.value) {
      currentPage.value++
      await list(options)
    }
  }

  /**
   * Ir a la página anterior
   */
  async function prevPage (options: ListFilesOptions = {}) {
    if (hasPrev.value) {
      currentPage.value--
      await list(options)
    }
  }

  /**
   * Ir a una página específica
   */
  async function goToPage (page: number, options: ListFilesOptions = {}) {
    currentPage.value = page
    await list(options)
  }

  /**
   * Recargar la lista actual
   */
  async function refresh (options: ListFilesOptions = {}) {
    await list(options)
  }

  return {
    // Estado
    files,
    currentFile,
    stats,
    loading,
    error,

    // WebSocket
    useWebSocketTransport,
    wsConnected,

    // Paginación
    currentPage,
    pageSize,
    totalFiles,
    totalPages,
    hasNext,
    hasPrev,

    // Computed
    isEmpty,
    hasFiles,

    // Métodos
    list,
    getById,

    // WebSocket
    connectWebSocket,
    disconnectWebSocket,
    toggleTransportMode,
    upload,
    download,
    deleteFile,
    updateMetadata,
    search,
    loadStats,
    nextPage,
    prevPage,
    goToPage,
    refresh,
  }
}
