<template>
  <v-container fluid>
    <v-row>
      <v-col cols="12">
        <div class="d-flex align-center justify-space-between mb-6">
          <div>
            <h1 class="text-h4 font-weight-bold">
              <v-icon class="mr-2" size="large">mdi-cloud-upload</v-icon>
              Subir Archivos
            </h1>
            <p class="text-subtitle-1 text-grey mt-2">
              Arrastra y suelta tus archivos o selecciónalos para subirlos
            </p>
          </div>
          <!-- Estado de conexión WebSocket -->
          <v-chip
            :color="statusColor"
            variant="flat"
          >
            <v-icon :icon="statusIcon" start :class="{ 'rotating-icon': connecting || reconnecting }" />
            {{ statusText }}
          </v-chip>
        </div>
      </v-col>
    </v-row>

    <v-row>
      <!-- Columna principal: Upload -->
      <v-col cols="12" lg="8">
        <!-- Zona de arrastre -->
        <v-card elevation="2">
          <v-card-text>
            <div
              class="drop-zone"
              :class="{ 'drop-zone--active': isDragging }"
              @click="openFileDialog"
              @dragenter.prevent="handleDragEnter"
              @dragleave.prevent="handleDragLeave"
              @dragover.prevent
              @drop.prevent="handleDrop"
            >
              <v-icon :color="isDragging ? 'primary' : 'grey'" size="100">
                {{ isDragging ? 'mdi-tray-arrow-down' : 'mdi-cloud-upload-outline' }}
              </v-icon>
              <h3 class="text-h5 mt-4">
                {{ isDragging ? '¡Suelta los archivos aquí!' : 'Arrastra archivos aquí' }}
              </h3>
              <p class="text-body-1 text-grey mt-2">
                o haz clic para seleccionar desde tu computadora
              </p>
              <v-btn
                class="mt-4"
                color="primary"
                prepend-icon="mdi-file-plus"
                size="large"
                variant="outlined"
              >
                Seleccionar Archivos
              </v-btn>
              <p class="text-caption text-grey mt-4">
                Tamaño máximo: {{ formatFileSize(maxFileSize) }} por archivo
              </p>
            </div>

            <input
              ref="fileInput"
              accept="*/*"
              multiple
              style="display: none"
              type="file"
              @change="handleFileSelect"
            >
          </v-card-text>
        </v-card>

        <!-- Formulario de Metadata (opcional) -->
        <v-expand-transition>
          <v-card v-if="selectedFiles.length > 0 && !hasStartedUpload" class="mt-4" elevation="2">
            <v-card-title>
              <v-icon class="mr-2">mdi-tag-multiple</v-icon>
              Metadata Opcional
            </v-card-title>
            <v-divider />
            <v-card-text>
              <v-row>
                <v-col cols="12">
                  <v-text-field
                    v-model="metadata.tags"
                    density="comfortable"
                    hint="Separadas por comas"
                    label="Etiquetas"
                    placeholder="Ej: trabajo, importante, personal"
                    prepend-inner-icon="mdi-tag"
                    variant="outlined"
                  />
                </v-col>
                <v-col cols="12">
                  <v-textarea
                    v-model="metadata.description"
                    density="comfortable"
                    label="Descripción"
                    placeholder="Descripción opcional de los archivos"
                    prepend-inner-icon="mdi-text"
                    rows="2"
                    variant="outlined"
                  />
                </v-col>
              </v-row>
            </v-card-text>
          </v-card>
        </v-expand-transition>

        <!-- Lista de archivos -->
        <v-expand-transition>
          <v-card v-if="selectedFiles.length > 0" class="mt-4" elevation="2">
            <v-card-title class="d-flex align-center justify-space-between">
              <div>
                <v-icon class="mr-2">mdi-file-multiple</v-icon>
                Archivos ({{ selectedFiles.length }})
              </div>
              <div v-if="hasStartedUpload" class="text-body-2">
                <v-chip class="mr-2" color="primary" size="small">
                  <v-icon start>mdi-upload</v-icon>
                  Activos: {{ activeUploads }}
                </v-chip>
                <v-chip class="mr-2" color="success" size="small">
                  <v-icon start>mdi-check</v-icon>
                  Completados: {{ completedUploads }}
                </v-chip>
                <v-chip v-if="failedUploads > 0" color="error" size="small">
                  <v-icon start>mdi-alert</v-icon>
                  Errores: {{ failedUploads }}
                </v-chip>
              </div>
            </v-card-title>
            <v-divider />

            <!-- Progreso total -->
            <v-card-text v-if="hasStartedUpload" class="pb-0">
              <div class="d-flex align-center justify-space-between mb-2">
                <span class="text-body-2 font-weight-medium">Progreso Total</span>
                <span class="text-body-2 font-weight-bold">{{ totalProgress }}%</span>
              </div>
              <v-progress-linear
                color="primary"
                height="20"
                :model-value="totalProgress"
                rounded
              >
                <template #default>
                  <strong class="text-white">{{ totalProgress }}%</strong>
                </template>
              </v-progress-linear>
              <div class="text-caption text-grey mt-2 text-center">
                {{ formatFileSize(totalUploadedBytes) }} / {{ formatFileSize(totalBytes) }}
              </div>
            </v-card-text>

            <v-divider v-if="hasStartedUpload" class="mt-4" />

            <!-- Lista de archivos individuales -->
            <v-list class="pa-0">
              <template v-for="(file, index) in selectedFiles" :key="index">
                <v-list-item class="px-4 py-3">
                  <template #prepend>
                    <v-avatar :color="getFileColor(file.type)" size="48">
                      <v-icon color="white" size="24">
                        {{ getFileIcon(file.type) }}
                      </v-icon>
                    </v-avatar>
                  </template>

                  <v-list-item-title class="font-weight-medium">
                    {{ file.name }}
                  </v-list-item-title>
                  <v-list-item-subtitle class="mt-1">
                    {{ formatFileSize(file.size) }}
                    <template v-if="getFileProgress(index)">
                      • {{ getFileProgress(index)?.status }}
                    </template>
                  </v-list-item-subtitle>

                  <!-- Progreso del archivo -->
                  <template v-if="getFileProgress(index)">
                    <div class="mt-3">
                      <div class="d-flex align-center justify-space-between mb-1">
                        <span class="text-caption">
                          {{ getFileProgress(index)?.percentage }}%
                        </span>
                        <span v-if="getFileProgress(index)?.status === 'uploading'" class="text-caption text-grey">
                          {{ formatSpeed(getFileProgress(index)?.speed || 0) }}
                          • {{ formatTime(getFileProgress(index)?.estimatedTime || 0) }} restante
                        </span>
                      </div>
                      <v-progress-linear
                        :color="getProgressColor(getFileProgress(index)?.status)"
                        height="8"
                        :model-value="getFileProgress(index)?.percentage"
                        rounded
                      />
                    </div>
                  </template>

                  <template #append>
                    <!-- Botón eliminar (antes de subir) -->
                    <v-btn
                      v-if="!getFileProgress(index)"
                      color="error"
                      icon="mdi-close"
                      size="small"
                      variant="text"
                      @click="removeFile(index)"
                    />
                    <!-- Estado de subida -->
                    <template v-else>
                      <v-btn
                        v-if="getFileProgress(index)?.status === 'uploading'"
                        color="warning"
                        icon="mdi-close-circle"
                        size="small"
                        variant="text"
                        @click="cancelFileUpload(index)"
                      />
                      <v-icon
                        v-else-if="getFileProgress(index)?.status === 'completed'"
                        color="success"
                        size="large"
                      >
                        mdi-check-circle
                      </v-icon>
                      <v-icon
                        v-else-if="getFileProgress(index)?.status === 'error'"
                        color="error"
                        size="large"
                      >
                        mdi-alert-circle
                      </v-icon>
                      <v-icon
                        v-else-if="getFileProgress(index)?.status === 'cancelled'"
                        color="warning"
                        size="large"
                      >
                        mdi-cancel
                      </v-icon>
                    </template>
                  </template>
                </v-list-item>
                <v-divider v-if="index < selectedFiles.length - 1" />
              </template>
            </v-list>

            <v-divider />
            <v-card-actions class="px-4 py-3">
              <v-btn
                v-if="!hasStartedUpload"
                color="error"
                prepend-icon="mdi-delete"
                variant="text"
                @click="clearAll"
              >
                Limpiar Todo
              </v-btn>
              <v-btn
                v-else
                color="primary"
                prepend-icon="mdi-broom"
                variant="text"
                @click="clearCompleted"
              >
                Limpiar Completados
              </v-btn>
              <v-spacer />
              <v-btn
                v-if="!hasStartedUpload"
                color="primary"
                :disabled="!isConnected || selectedFiles.length === 0"
                prepend-icon="mdi-upload"
                size="large"
                @click="startUpload"
              >
                Subir {{ selectedFiles.length }} archivo{{ selectedFiles.length !== 1 ? 's' : '' }}
              </v-btn>
            </v-card-actions>
          </v-card>
        </v-expand-transition>

        <!-- Mensaje cuando no hay archivos -->
        <v-card v-if="selectedFiles.length === 0 && !hasStartedUpload" class="mt-4" variant="outlined">
          <v-card-text class="text-center py-8">
            <v-icon color="grey" size="64">mdi-file-question</v-icon>
            <p class="text-h6 mt-4 text-grey">
              No hay archivos seleccionados
            </p>
            <p class="text-body-2 text-grey">
              Arrastra archivos o haz clic en el área de arriba para comenzar
            </p>
          </v-card-text>
        </v-card>
      </v-col>

      <!-- Columna lateral: Información y Estadísticas -->
      <v-col cols="12" lg="4">
        <!-- Información -->
        <v-card elevation="2">
          <v-card-title>
            <v-icon class="mr-2">mdi-information</v-icon>
            Información
          </v-card-title>
          <v-divider />
          <v-card-text>
            <v-list density="compact">
              <v-list-item>
                <template #prepend>
                  <v-icon color="primary">mdi-file-multiple</v-icon>
                </template>
                <v-list-item-title class="font-weight-medium">
                  Múltiples archivos
                </v-list-item-title>
                <v-list-item-subtitle>
                  Sube varios archivos simultáneamente
                </v-list-item-subtitle>
              </v-list-item>

              <v-list-item>
                <template #prepend>
                  <v-icon color="orange">mdi-weight</v-icon>
                </template>
                <v-list-item-title class="font-weight-medium">
                  Tamaño máximo
                </v-list-item-title>
                <v-list-item-subtitle>
                  {{ formatFileSize(maxFileSize) }} por archivo
                </v-list-item-subtitle>
              </v-list-item>

              <v-list-item>
                <template #prepend>
                  <v-icon color="success">mdi-file-check</v-icon>
                </template>
                <v-list-item-title class="font-weight-medium">
                  Formatos aceptados
                </v-list-item-title>
                <v-list-item-subtitle>
                  Todos los tipos de archivo
                </v-list-item-subtitle>
              </v-list-item>

              <v-list-item>
                <template #prepend>
                  <v-icon color="info">mdi-web</v-icon>
                </template>
                <v-list-item-title class="font-weight-medium">
                  Protocolo WebSocket
                </v-list-item-title>
                <v-list-item-subtitle>
                  Subida con chunking automático
                </v-list-item-subtitle>
              </v-list-item>
            </v-list>
          </v-card-text>
        </v-card>

        <!-- Estadísticas de la sesión -->
        <v-card v-if="hasStartedUpload" class="mt-4" elevation="2">
          <v-card-title>
            <v-icon class="mr-2">mdi-chart-line</v-icon>
            Estadísticas de Sesión
          </v-card-title>
          <v-divider />
          <v-card-text>
            <v-row dense>
              <v-col cols="6">
                <v-card color="primary" variant="tonal">
                  <v-card-text class="text-center">
                    <div class="text-h4 font-weight-bold">
                      {{ activeUploads }}
                    </div>
                    <div class="text-caption">Activos</div>
                  </v-card-text>
                </v-card>
              </v-col>
              <v-col cols="6">
                <v-card color="success" variant="tonal">
                  <v-card-text class="text-center">
                    <div class="text-h4 font-weight-bold">
                      {{ completedUploads }}
                    </div>
                    <div class="text-caption">Completados</div>
                  </v-card-text>
                </v-card>
              </v-col>
              <v-col v-if="failedUploads > 0" cols="12">
                <v-card color="error" variant="tonal">
                  <v-card-text class="text-center">
                    <div class="text-h4 font-weight-bold">
                      {{ failedUploads }}
                    </div>
                    <div class="text-caption">Con Errores</div>
                  </v-card-text>
                </v-card>
              </v-col>
            </v-row>
          </v-card-text>
        </v-card>

        <!-- Ayuda -->
        <v-card class="mt-4" color="info" variant="tonal">
          <v-card-text>
            <div class="d-flex align-center">
              <v-icon class="mr-3" size="large">mdi-help-circle</v-icon>
              <div>
                <div class="font-weight-medium">¿Necesitas ayuda?</div>
                <div class="text-caption mt-1">
                  Los archivos se suben usando WebSocket para mayor velocidad y confiabilidad
                </div>
              </div>
            </div>
          </v-card-text>
        </v-card>
      </v-col>
    </v-row>

    <!-- Snackbar para notificaciones -->
    <v-snackbar
      v-model="snackbar.show"
      :color="snackbar.color"
      :timeout="3000"
    >
      {{ snackbar.message }}
      <template #actions>
        <v-btn
          variant="text"
          @click="snackbar.show = false"
        >
          Cerrar
        </v-btn>
      </template>
    </v-snackbar>
  </v-container>
</template>

<script lang="ts" setup>
  import type { FileUploadProgress } from '@/types/websocket.types'
  import { ref } from 'vue'
  import { useFileUpload } from '@/composables/useFileUpload'
  import { useWebSocketMonitor } from '@/composables/useWebSocketMonitor'
  import { env } from '@/config/env'

  // Composables
  const {
    uploadQueue,
    isConnected,
    totalProgress,
    totalUploadedBytes,
    totalBytes,
    activeUploads,
    completedUploads,
    failedUploads,
    uploadMultiple,
    cancelUpload,
    clearCompleted: clearCompletedFiles,
  } = useFileUpload()

  const {
    connecting,
    reconnecting,
    statusColor,
    statusText,
    statusIcon,
  } = useWebSocketMonitor()

  // Refs
  const fileInput = ref<HTMLInputElement>()
  const selectedFiles = ref<File[]>([])
  const isDragging = ref(false)
  const dragCounter = ref(0)
  const hasStartedUpload = ref(false)
  const fileIdMap = ref<Map<number, string>>(new Map())

  // Metadata
  const metadata = ref({
    tags: '',
    description: '',
  })

  // Snackbar
  const snackbar = ref({
    show: false,
    message: '',
    color: 'success',
  })

  // Configuración
  const maxFileSize = 30 * 1024 * 1024 // 30 MB - Backend soporta hasta 50 MB
  const MAX_WEBSOCKET_FILE_SIZE = 30 * 1024 * 1024 // 30 MB

  // Métodos de drag & drop
  function handleDragEnter () {
    dragCounter.value++
    isDragging.value = true
  }

  function handleDragLeave () {
    dragCounter.value--
    if (dragCounter.value === 0) {
      isDragging.value = false
    }
  }

  function handleDrop (event: DragEvent) {
    isDragging.value = false
    dragCounter.value = 0

    if (event.dataTransfer?.files) {
      const files = Array.from(event.dataTransfer.files)
      addFiles(files)
    }
  }

  function openFileDialog () {
    fileInput.value?.click()
  }

  function handleFileSelect (event: Event) {
    const target = event.target as HTMLInputElement
    if (target.files) {
      const files = Array.from(target.files)
      addFiles(files)
    }
    // Resetear input para permitir seleccionar el mismo archivo
    target.value = ''
  }

  function addFiles (files: File[]) {
    // Validar archivos
    const validFiles: File[] = []
    const errors: string[] = []

    for (const file of files) {
      if (file.size > maxFileSize) {
        errors.push(`${file.name}: Excede el tamaño máximo (${formatFileSize(maxFileSize)})`)
        continue
      }

      // Verificar duplicados
      const isDuplicate = selectedFiles.value.some(f =>
        f.name === file.name && f.size === file.size,
      )

      if (isDuplicate) {
        errors.push(`${file.name}: Ya está en la lista`)
        continue
      }

      validFiles.push(file)
    }

    selectedFiles.value.push(...validFiles)

    // Mostrar notificaciones
    if (validFiles.length > 0) {
      const count = validFiles.length
      const pluralFiles = count === 1 ? '' : 's'
      const pluralAdded = count === 1 ? '' : 's'
      showNotification(
        `${count} archivo${pluralFiles} agregado${pluralAdded}`,
        'success',
      )
    }

    if (errors.length > 0 && errors[0]) {
      showNotification(errors[0], 'error')
    }
  }

  function removeFile (index: number) {
    selectedFiles.value.splice(index, 1)
  }

  function clearAll () {
    selectedFiles.value = []
    metadata.value = {
      category: '',
      tags: '',
      description: '',
    }
  }

  async function startUpload () {
    if (!isConnected.value) {
      showNotification('Conectando a WebSocket, espera un momento...', 'warning')
      return
    }

    if (selectedFiles.value.length === 0) {
      return
    }

    hasStartedUpload.value = true

    showNotification(
      `Subiendo ${selectedFiles.value.length} archivo(s) secuencialmente...`,
      'info',
    )

    // Subir archivos SECUENCIALMENTE con metadata
    const fileIds = await uploadMultiple(selectedFiles.value, {
      onProgress: () => {
      // El progreso se actualiza automáticamente en uploadQueue
      },
      onComplete: result => {
        showNotification(`✅ ${result.fileName} subido exitosamente`, 'success')
      },
      onError: error => {
        showNotification(`❌ Error: ${error.message}`, 'error')
      },
      metadata: {
        category: metadata.value.category,
        tags: metadata.value.tags.split(',').map(t => t.trim()).filter(Boolean),
        description: metadata.value.description,
      },
    })

    // Mapear índices de archivos a sus IDs
    for (const [index, id] of fileIds.entries()) {
      fileIdMap.value.set(index, id)
    }
    
    showNotification('Todos los archivos procesados', 'info')
  }

  function getFileProgress (index: number): FileUploadProgress | null {
    const fileId = fileIdMap.value.get(index)
    if (!fileId) return null

    const item = uploadQueue.value.find(item => item.metadata.id === fileId)
    return item?.progress || null
  }

  function cancelFileUpload (index: number) {
    const fileId = fileIdMap.value.get(index)
    if (fileId) {
      cancelUpload(fileId)
      showNotification('Subida cancelada', 'warning')
    }
  }

  function clearCompleted () {
    clearCompletedFiles()
    showNotification('Archivos completados eliminados', 'info')
  }

  function getProgressColor (status?: string): string {
    switch (status) {
      case 'uploading': {
        return 'primary'
      }
      case 'completed': {
        return 'success'
      }
      case 'error': {
        return 'error'
      }
      case 'cancelled': {
        return 'warning'
      }
      default: {
        return 'grey'
      }
    }
  }

  function showNotification (message: string, color: string) {
    snackbar.value = {
      show: true,
      message,
      color,
    }
  }

  // Utilidades
  function getFileIcon (mimeType: string): string {
    if (mimeType.startsWith('image/')) return 'mdi-file-image'
    if (mimeType.startsWith('video/')) return 'mdi-file-video'
    if (mimeType.startsWith('audio/')) return 'mdi-file-music'
    if (mimeType.includes('pdf')) return 'mdi-file-pdf-box'
    if (mimeType.includes('word') || mimeType.includes('document')) return 'mdi-file-word'
    if (mimeType.includes('excel') || mimeType.includes('spreadsheet')) return 'mdi-file-excel'
    if (mimeType.includes('powerpoint') || mimeType.includes('presentation')) return 'mdi-file-powerpoint'
    if (mimeType.includes('zip') || mimeType.includes('rar') || mimeType.includes('7z')) return 'mdi-folder-zip'
    return 'mdi-file-document'
  }

  function getFileColor (mimeType: string): string {
    if (mimeType.startsWith('image/')) return 'blue'
    if (mimeType.startsWith('video/')) return 'purple'
    if (mimeType.startsWith('audio/')) return 'orange'
    if (mimeType.includes('pdf')) return 'red'
    if (mimeType.includes('word') || mimeType.includes('document')) return 'blue-darken-2'
    if (mimeType.includes('excel') || mimeType.includes('spreadsheet')) return 'green'
    if (mimeType.includes('powerpoint') || mimeType.includes('presentation')) return 'orange-darken-2'
    if (mimeType.includes('zip') || mimeType.includes('rar')) return 'amber'
    return 'grey'
  }

  function formatFileSize (bytes: number): string {
    if (bytes === 0) return '0 B'
    const k = 1024
    const sizes = ['B', 'KB', 'MB', 'GB']
    const i = Math.floor(Math.log(bytes) / Math.log(k))
    return `${(bytes / Math.pow(k, i)).toFixed(2)} ${sizes[i]}`
  }

  function formatSpeed (bytesPerSecond: number): string {
    return `${formatFileSize(bytesPerSecond)}/s`
  }

  function formatTime (seconds: number): string {
    if (!Number.isFinite(seconds) || seconds < 0) return '--:--'

    const hours = Math.floor(seconds / 3600)
    const minutes = Math.floor((seconds % 3600) / 60)
    const secs = Math.floor(seconds % 60)

    if (hours > 0) {
      return `${hours}:${minutes.toString().padStart(2, '0')}:${secs.toString().padStart(2, '0')}`
    }
    return `${minutes}:${secs.toString().padStart(2, '0')}`
  }
</script>

<style scoped>
.drop-zone {
  border: 3px dashed rgba(var(--v-theme-primary), 0.3);
  border-radius: 16px;
  padding: 80px 40px;
  text-align: center;
  cursor: pointer;
  transition: all 0.3s cubic-bezier(0.4, 0, 0.2, 1);
  background: rgba(var(--v-theme-surface), 0.5);
}

.drop-zone:hover {
  border-color: rgb(var(--v-theme-primary));
  background-color: rgba(var(--v-theme-primary), 0.05);
  transform: translateY(-2px);
}

.drop-zone--active {
  border-color: rgb(var(--v-theme-primary));
  background-color: rgba(var(--v-theme-primary), 0.1);
  transform: scale(1.02);
  box-shadow: 0 8px 24px rgba(var(--v-theme-primary), 0.2);
}

.v-list-item {
  border-radius: 0;
}

.v-list-item:hover {
  background-color: rgba(var(--v-theme-on-surface), 0.04);
}

/* Animación para ícono rotatorio */
@keyframes rotate {
  from {
    transform: rotate(0deg);
  }
  to {
    transform: rotate(360deg);
  }
}

.rotating-icon {
  animation: rotate 2s linear infinite;
}
</style>
