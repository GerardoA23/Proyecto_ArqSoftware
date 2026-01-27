/**
 * File Types
 * Tipos para la gestión de archivos
 */

/**
 * Información de archivo
 */
export interface FileInfo {
  id: string
  name: string
  originalName: string
  mimeType: string
  size: number
  path: string
  url: string
  thumbnailUrl?: string
  metadata?: FileMetadata
  uploadedBy: string
  uploadedAt: string
  updatedAt?: string
  status: FileStatus
  category?: string
  tags?: string[]
  description?: string
}

/**
 * Metadata adicional del archivo
 */
export interface FileMetadata {
  [key: string]: any
  width?: number
  height?: number
  duration?: number
  encoding?: string
  bitrate?: number
  hash?: string
  checksum?: string
}

/**
 * Estados del archivo
 */
export enum FileStatus {
  UPLOADING = 'uploading',
  PROCESSING = 'processing',
  AVAILABLE = 'available',
  ERROR = 'error',
  DELETED = 'deleted',
}

/**
 * Parámetros de filtrado
 */
export interface FileFilterParams {
  search?: string
  category?: string
  tags?: string[]
  mimeType?: string
  status?: FileStatus
  uploadedBy?: string
  fromDate?: string
  toDate?: string
  minSize?: number
  maxSize?: number
}

/**
 * Parámetros de ordenamiento
 */
export interface FileSortParams {
  field: 'name' | 'size' | 'uploadedAt' | 'updatedAt'
  order: 'asc' | 'desc'
}

/**
 * Parámetros de paginación
 */
export interface PaginationParams {
  page: number
  limit: number
  sort?: FileSortParams
}

/**
 * Respuesta paginada
 */
export interface PaginatedResponse<T> {
  data: T[]
  pagination: {
    page: number
    limit: number
    total: number
    totalPages: number
    hasNext: boolean
    hasPrev: boolean
  }
}

/**
 * Opciones para listar archivos
 */
export interface ListFilesOptions {
  page?: number
  limit?: number
  sort?: FileSortParams
  filters?: FileFilterParams
}

/**
 * Respuesta de listado de archivos
 */
export type ListFilesResponse = PaginatedResponse<FileInfo>

/**
 * Opciones para obtener archivo
 */
export interface GetFileOptions {
  includeMetadata?: boolean
  includeUrl?: boolean
}

/**
 * Respuesta de archivo individual
 */
export interface GetFileResponse {
  file: FileInfo
}

/**
 * Estadísticas de archivos
 */
export interface FileStats {
  totalFiles: number
  totalSize: number
  byMimeType: Record<string, number>
  byStatus: Record<FileStatus, number>
  byCategory: Record<string, number>
  recentUploads: number
}
