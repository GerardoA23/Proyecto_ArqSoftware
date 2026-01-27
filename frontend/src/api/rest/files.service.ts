/**
 * Servicio REST para gestión de archivos
 */

import type { ApiResponse } from '@/types/api.types'
import type {
  FileInfo,
  FileStats,
  GetFileOptions,
  ListFilesOptions,
  ListFilesResponse,
} from '@/types/file.types'
import { API_CONFIG } from '@/config/api.config'
import { FileStatus } from '@/types/file.types'
import { http } from './client'

function mapBackendFileToFileInfo (backendFile: any): FileInfo {
  return {
    id: backendFile.fileId || backendFile.id,
    name: backendFile.filename || backendFile.name,
    originalName: backendFile.filename || backendFile.originalName || backendFile.name,
    mimeType: backendFile.contentType || backendFile.mimeType,
    size: backendFile.size,
    path: backendFile.path || '',
    url: backendFile.url || `/api/files/${backendFile.fileId || backendFile.id}/download`,
    status: mapBackendStatus(backendFile.status),
    uploadedBy: backendFile.userId || backendFile.uploadedBy || 'unknown',
    uploadedAt: backendFile.uploadDate || backendFile.uploadedAt || new Date().toISOString(),
    description: backendFile.description || '',
    metadata: {
      hash: backendFile.hash,
    },
  }
}

function mapBackendStatus (status: string): FileStatus {
  const upperStatus = (status || '').toUpperCase()
  switch (upperStatus) {
    case 'PENDING':
    case 'PROCESSING': {
      return FileStatus.PROCESSING
    }
    case 'AVAILABLE':
    case 'PROCESSED':
    case 'COMPLETED': {
      return FileStatus.AVAILABLE
    }
    case 'UPLOADING': {
      return FileStatus.UPLOADING
    }
    case 'ERROR':
    case 'FAILED': {
      return FileStatus.ERROR
    }
    case 'DELETED': {
      return FileStatus.DELETED
    }
    default: {
      return FileStatus.PROCESSING
    }
  }
}

export const filesService = {
  /**
   * Listar archivos con paginación y filtros
   */
  async list (options: ListFilesOptions = {}): Promise<ListFilesResponse> {
    const {
      page = 1,
      limit = 20,
      sort,
      filters,
    } = options

    const params: Record<string, any> = {
      page,
      limit,
    }

    // Ordenamiento
    if (sort) {
      params.sortBy = sort.field
      params.sortOrder = sort.order
    }

    // Filtros
    if (filters) {
      if (filters.search) {
        params.search = filters.search
      }
      if (filters.category) {
        params.category = filters.category
      }
      if (filters.tags) {
        params.tags = filters.tags.join(',')
      }
      if (filters.mimeType) {
        params.mimeType = filters.mimeType
      }
      if (filters.status) {
        params.status = filters.status
      }
      if (filters.uploadedBy) {
        params.uploadedBy = filters.uploadedBy
      }
      if (filters.fromDate) {
        params.fromDate = filters.fromDate
      }
      if (filters.toDate) {
        params.toDate = filters.toDate
      }
      if (filters.minSize) {
        params.minSize = filters.minSize
      }
      if (filters.maxSize) {
        params.maxSize = filters.maxSize
      }
    }

    const response = await http.get<ApiResponse<ListFilesResponse>>(
      API_CONFIG.endpoints.files.list,
      { params },
    )

    return response.data.data
  },

  /**
   * Obtener archivo por ID
   */
  async getById (fileId: string, options: GetFileOptions = {}): Promise<FileInfo> {
    const params: Record<string, any> = {}

    if (options.includeMetadata !== undefined) {
      params.includeMetadata = options.includeMetadata
    }
    if (options.includeUrl !== undefined) {
      params.includeUrl = options.includeUrl
    }

    const response = await http.get<ApiResponse<any>>(
      `${API_CONFIG.endpoints.files.list}/${fileId}`,
      { params },
    )

    // Mapear la respuesta del backend al formato FileInfo
    const backendFile = response.data.data.file
    return mapBackendFileToFileInfo(backendFile)
  },

  /**
   * Obtener metadata de un archivo
   */
  async getMetadata (fileId: string): Promise<FileInfo> {
    const response = await http.get<ApiResponse<{ file: FileInfo }>>(
      `${API_CONFIG.endpoints.files.metadata}/${fileId}`,
    )

    return response.data.data.file
  },

  /**
   * Subir archivo (HTTP multipart)
   */
  async upload (
    file: File,
    options: {
      category?: string
      tags?: string[]
      description?: string
      onProgress?: (progress: number) => void
    } = {},
  ): Promise<FileInfo> {
    const formData = new FormData()
    formData.append('file', file)

    if (options.category) {
      formData.append('category', options.category)
    }
    if (options.tags) {
      formData.append('tags', JSON.stringify(options.tags))
    }
    if (options.description) {
      formData.append('description', options.description)
    }

    const response = await http.upload<ApiResponse<{ file: FileInfo }>>(
      API_CONFIG.endpoints.files.upload,
      formData,
      {
        onUploadProgress: progressEvent => {
          if (options.onProgress && progressEvent.total) {
            const percentage = Math.round(
              (progressEvent.loaded * 100) / progressEvent.total,
            )
            options.onProgress(percentage)
          }
        },
      },
    )

    return response.data.data.file
  },

  /**
   * Descargar archivo
   */
  async download (fileId: string, filename?: string): Promise<void> {
    const response = await http.download(
      `${API_CONFIG.endpoints.files.download}/${fileId}`,
    )

    // Crear blob y descargar
    const blob = new Blob([response.data])
    const url = window.URL.createObjectURL(blob)
    const link = document.createElement('a')
    link.href = url
    link.download = filename || `file-${fileId}`
    document.body.append(link)
    link.click()
    link.remove()
    window.URL.revokeObjectURL(url)
  },

  /**
   * Eliminar archivo
   */
  async delete (fileId: string): Promise<void> {
    await http.delete(`${API_CONFIG.endpoints.files.delete}/${fileId}`)
  },

  /**
   * Actualizar metadata del archivo
   */
  async updateMetadata (
    fileId: string,
    metadata: {
      name?: string
      category?: string
      tags?: string[]
      description?: string
    },
  ): Promise<FileInfo> {
    const response = await http.patch<ApiResponse<{ file: FileInfo }>>(
      `${API_CONFIG.endpoints.files.list}/${fileId}`,
      metadata,
    )

    return response.data.data.file
  },

  /**
   * Subir múltiples archivos
   */
  async uploadMultiple (
    files: File[],
    options: {
      category?: string
      tags?: string[]
      onProgress?: (fileIndex: number, progress: number) => void
    } = {},
  ): Promise<FileInfo[]> {
    const uploads = files.map((file, index) =>
      this.upload(file, {
        ...options,
        onProgress: progress => {
          options.onProgress?.(index, progress)
        },
      }),
    )

    return Promise.all(uploads)
  },

  /**
   * Obtener estadísticas de archivos
   */
  async getStats (): Promise<FileStats> {
    const response = await http.get<ApiResponse<FileStats>>(
      `${API_CONFIG.endpoints.files.list}/stats`,
    )

    return response.data.data
  },

  /**
   * Buscar archivos
   */
  async search (
    query: string,
    options: Omit<ListFilesOptions, 'filters'> = {},
  ): Promise<ListFilesResponse> {
    return this.list({
      ...options,
      filters: {
        search: query,
      },
    })
  },

  /**
   * Agregar archivo compartido a mis archivos
   */
  async addSharedFileToMyFiles (fileId: string): Promise<FileInfo> {
    const response = await http.post<ApiResponse<{ file: any }>>(
      `${API_CONFIG.endpoints.files.list}/${fileId}/add-to-my-files`,
      {},
    )

    return mapBackendFileToFileInfo(response.data.data.file)
  },
}
