<template>
  <v-container fluid>
    <!-- Header con navegación -->
    <v-row>
      <v-col cols="12">
        <div class="d-flex align-center mb-6">
          <v-btn
            icon="mdi-arrow-left"
            size="small"
            variant="text"
            @click="goBack"
          />
          <div class="ml-4">
            <h1 class="text-h4 font-weight-bold">
              <v-icon class="mr-2" size="large">mdi-file-document</v-icon>
              Detalle del Documento
            </h1>
            <p class="text-subtitle-1 text-grey mt-1">
              Información completa del archivo
            </p>
          </div>
        </div>
      </v-col>
    </v-row>

    <!-- Alerta de error -->
    <v-row v-if="error">
      <v-col cols="12">
        <v-alert
          closable
          color="error"
          icon="mdi-alert-circle"
          type="error"
          @click:close="error = null"
        >
          {{ error }}
        </v-alert>
      </v-col>
    </v-row>

    <!-- Loading -->
    <v-row v-if="loading">
      <v-col cols="12">
        <v-card>
          <v-card-text class="text-center py-12">
            <v-progress-circular
              color="primary"
              indeterminate
              size="64"
            />
            <p class="text-h6 mt-4">
              Cargando información del archivo...
            </p>
          </v-card-text>
        </v-card>
      </v-col>
    </v-row>

    <!-- Contenido principal -->
    <v-row v-else-if="file">
      <!-- Columna principal: Información del archivo -->
      <v-col cols="12" lg="8">
        <!-- Card principal con información del archivo -->
        <v-card elevation="2">
          <v-card-title class="bg-primary">
            <div class="d-flex align-center justify-space-between">
              <div class="d-flex align-center">
                <v-avatar :color="getFileColor(file.mimeType)" size="64">
                  <v-icon color="white" size="32">
                    {{ getFileIcon(file.mimeType) }}
                  </v-icon>
                </v-avatar>
                <div class="ml-4">
                  <div class="text-h5 font-weight-bold text-white">
                    {{ file.name }}
                  </div>
                  <v-chip
                    class="mt-2"
                    :color="getStatusColor(file.status)"
                    size="small"
                  >
                    {{ getStatusLabel(file.status) }}
                  </v-chip>
                </div>
              </div>
            </div>
          </v-card-title>
          <v-divider />

          <!-- Información general -->
          <v-card-text class="pa-6">
            <div class="mb-6">
              <h3 class="text-h6 font-weight-bold mb-4">
                <v-icon class="mr-2">mdi-information</v-icon>
                Información General
              </h3>
              <v-row dense>
                <v-col cols="12" md="6">
                  <div class="info-item">
                    <div class="text-caption text-grey mb-1">
                      ID del Archivo
                    </div>
                    <div class="text-body-1 font-weight-medium">
                      <code class="code-box">{{ file.id }}</code>
                      <v-btn
                        class="ml-2"
                        icon="mdi-content-copy"
                        size="x-small"
                        variant="text"
                        @click="copyToClipboard(file.id)"
                      />
                    </div>
                  </div>
                </v-col>

                <v-col cols="12" md="6">
                  <div class="info-item">
                    <div class="text-caption text-grey mb-1">
                      Nombre Original
                    </div>
                    <div class="text-body-1 font-weight-medium">
                      {{ file.originalName }}
                    </div>
                  </div>
                </v-col>

                <v-col cols="12" md="6">
                  <div class="info-item">
                    <div class="text-caption text-grey mb-1">
                      Tipo MIME
                    </div>
                    <div class="text-body-1 font-weight-medium">
                      <v-chip size="small" variant="tonal">
                        {{ file.mimeType }}
                      </v-chip>
                    </div>
                  </div>
                </v-col>

                <v-col cols="12" md="6">
                  <div class="info-item">
                    <div class="text-caption text-grey mb-1">
                      Tamaño
                    </div>
                    <div class="text-body-1 font-weight-medium">
                      <v-chip color="grey-lighten-1" size="small" variant="tonal">
                        {{ formatFileSize(file.size) }}
                      </v-chip>
                    </div>
                  </div>
                </v-col>
              </v-row>
            </div>

            <v-divider class="my-6" />

            <!-- Metadata técnico -->
            <div class="mb-6">
              <h3 class="text-h6 font-weight-bold mb-4">
                <v-icon class="mr-2">mdi-code-tags</v-icon>
                Metadata Técnico
              </h3>
              <v-row dense>
                <v-col v-if="file.metadata?.hash" cols="12">
                  <div class="info-item">
                    <div class="text-caption text-grey mb-1">
                      Hash (Checksum)
                    </div>
                    <div class="text-body-1 font-weight-medium d-flex align-center">
                      <code class="code-box">{{ file.metadata.hash }}</code>
                      <v-btn
                        class="ml-2"
                        icon="mdi-content-copy"
                        size="x-small"
                        variant="text"
                        @click="copyToClipboard(file.metadata.hash)"
                      />
                    </div>
                  </div>
                </v-col>

                <v-col cols="12" md="6">
                  <div class="info-item">
                    <div class="text-caption text-grey mb-1">
                      Subido por
                    </div>
                    <div class="text-body-1 font-weight-medium">
                      <v-avatar class="mr-2" color="primary" size="24">
                        <v-icon color="white" size="12">mdi-account</v-icon>
                      </v-avatar>
                      {{ file.uploadedBy }}
                    </div>
                  </div>
                </v-col>

                <v-col cols="12" md="6">
                  <div class="info-item">
                    <div class="text-caption text-grey mb-1">
                      Fecha de Subida
                    </div>
                    <div class="text-body-1 font-weight-medium">
                      <v-icon class="mr-1" size="small">mdi-calendar</v-icon>
                      {{ formatFullDate(file.uploadedAt) }}
                    </div>
                  </div>
                </v-col>
              </v-row>
            </div>

            <v-divider v-if="file.category || file.description || (file.tags && file.tags.length > 0)" class="my-6" />

            <!-- Clasificación y descripción -->
            <div v-if="file.category || file.description || (file.tags && file.tags.length > 0)" class="mb-6">
              <h3 class="text-h6 font-weight-bold mb-4">
                <v-icon class="mr-2">mdi-tag-multiple</v-icon>
                Clasificación
              </h3>
              <v-row dense>
                <v-col v-if="file.category" cols="12" md="6">
                  <div class="info-item">
                    <div class="text-caption text-grey mb-1">
                      Categoría
                    </div>
                    <div class="text-body-1 font-weight-medium">
                      <v-chip color="primary" size="small" variant="tonal">
                        <v-icon size="small" start>mdi-folder</v-icon>
                        {{ file.category }}
                      </v-chip>
                    </div>
                  </div>
                </v-col>

                <v-col v-if="file.tags && file.tags.length > 0" cols="12">
                  <div class="info-item">
                    <div class="text-caption text-grey mb-1">
                      Etiquetas
                    </div>
                    <div class="d-flex flex-wrap gap-2 mt-2">
                      <v-chip
                        v-for="tag in file.tags"
                        :key="tag"
                        color="info"
                        size="small"
                        variant="outlined"
                      >
                        <v-icon size="small" start>mdi-tag</v-icon>
                        {{ tag }}
                      </v-chip>
                    </div>
                  </div>
                </v-col>

                <v-col v-if="file.description" cols="12">
                  <div class="info-item">
                    <div class="text-caption text-grey mb-1">
                      Descripción
                    </div>
                    <div class="text-body-1 font-weight-medium mt-2">
                      {{ file.description }}
                    </div>
                  </div>
                </v-col>
              </v-row>
            </div>
          </v-card-text>

          <v-divider />

          <!-- Acciones -->
          <v-card-actions class="pa-4">
            <v-btn
              color="primary"
              prepend-icon="mdi-download"
              size="large"
              variant="flat"
              @click="handleDownload"
            >
              Descargar
            </v-btn>
            <v-btn
              color="error"
              prepend-icon="mdi-delete"
              size="large"
              variant="outlined"
              @click="confirmDelete"
            >
              Eliminar
            </v-btn>
            <v-spacer />
            <v-btn
              prepend-icon="mdi-arrow-left"
              variant="text"
              @click="goBack"
            >
              Volver a la lista
            </v-btn>
          </v-card-actions>
        </v-card>
      </v-col>

      <!-- Columna lateral: Acciones rápidas y metadatos adicionales -->
      <v-col cols="12" lg="4">
        <!-- Acciones rápidas -->
        <v-card elevation="2">
          <v-card-title>
            <v-icon class="mr-2">mdi-lightning-bolt</v-icon>
            Acciones Rápidas
          </v-card-title>
          <v-divider />
          <v-card-text>
            <v-list density="compact">
              <v-list-item @click="handleDownload">
                <template #prepend>
                  <v-icon color="primary">mdi-download</v-icon>
                </template>
                <v-list-item-title class="font-weight-medium">
                  Descargar Archivo
                </v-list-item-title>
                <v-list-item-subtitle>
                  Descargar a tu dispositivo
                </v-list-item-subtitle>
              </v-list-item>

              <v-list-item @click="copyLink">
                <template #prepend>
                  <v-icon color="info">mdi-link</v-icon>
                </template>
                <v-list-item-title class="font-weight-medium">
                  Copiar Enlace
                </v-list-item-title>
                <v-list-item-subtitle>
                  Compartir ID del archivo
                </v-list-item-subtitle>
              </v-list-item>

              <v-list-item @click="confirmDelete">
                <template #prepend>
                  <v-icon color="error">mdi-delete</v-icon>
                </template>
                <v-list-item-title class="font-weight-medium">
                  Eliminar Archivo
                </v-list-item-title>
                <v-list-item-subtitle>
                  Eliminar permanentemente
                </v-list-item-subtitle>
              </v-list-item>
            </v-list>
          </v-card-text>
        </v-card>

        <!-- Información estadística -->
        <v-card class="mt-4" elevation="2">
          <v-card-title>
            <v-icon class="mr-2">mdi-chart-box</v-icon>
            Estadísticas
          </v-card-title>
          <v-divider />
          <v-card-text>
            <v-row dense>
              <v-col cols="12">
                <v-card color="primary" variant="tonal">
                  <v-card-text class="text-center">
                    <v-icon color="primary" size="32">mdi-harddisk</v-icon>
                    <div class="text-h5 font-weight-bold mt-2">
                      {{ formatFileSize(file.size) }}
                    </div>
                    <div class="text-caption">Tamaño del Archivo</div>
                  </v-card-text>
                </v-card>
              </v-col>

              <v-col cols="12">
                <v-card color="success" variant="tonal">
                  <v-card-text class="text-center">
                    <v-icon color="success" size="32">mdi-clock-outline</v-icon>
                    <div class="text-body-1 font-weight-bold mt-2">
                      {{ formatRelativeTime(file.uploadedAt) }}
                    </div>
                    <div class="text-caption">Tiempo desde subida</div>
                  </v-card-text>
                </v-card>
              </v-col>
            </v-row>
          </v-card-text>
        </v-card>

        <!-- Información del sistema -->
        <v-card class="mt-4" color="info" variant="tonal">
          <v-card-text>
            <div class="d-flex align-center">
              <v-icon class="mr-3" size="large">mdi-information</v-icon>
              <div>
                <div class="font-weight-medium">Información del Sistema</div>
                <div class="text-caption mt-1">
                  Este archivo está almacenado de forma segura en nuestros servidores.
                </div>
              </div>
            </div>
          </v-card-text>
        </v-card>
      </v-col>
    </v-row>

    <!-- Dialog de confirmación de eliminación -->
    <v-dialog v-model="deleteDialog" max-width="500">
      <v-card>
        <v-card-title class="text-h5 bg-error">
          <v-icon class="mr-2">mdi-alert</v-icon>
          Confirmar Eliminación
        </v-card-title>
        <v-card-text class="pt-6">
          <p class="text-body-1">
            ¿Estás seguro de que deseas eliminar este archivo?
          </p>
          <v-alert class="mt-4" color="warning" icon="mdi-alert" variant="tonal">
            <strong>{{ file?.name }}</strong>
            <div class="text-caption mt-1">
              Esta acción no se puede deshacer
            </div>
          </v-alert>
        </v-card-text>
        <v-card-actions>
          <v-spacer />
          <v-btn variant="text" @click="deleteDialog = false">
            Cancelar
          </v-btn>
          <v-btn color="error" variant="flat" @click="handleDelete">
            Eliminar
          </v-btn>
        </v-card-actions>
      </v-card>
    </v-dialog>

    <!-- Snackbar para notificaciones -->
    <v-snackbar
      v-model="snackbar.show"
      :color="snackbar.color"
      :timeout="3000"
    >
      {{ snackbar.message }}
      <template #actions>
        <v-btn icon="mdi-close" size="small" variant="text" @click="snackbar.show = false" />
      </template>
    </v-snackbar>
  </v-container>
</template>

<script lang="ts" setup>
  import type { FileInfo } from '@/types/file.types'
  import { onMounted, ref } from 'vue'
  import { useRoute, useRouter } from 'vue-router'
  import { useFiles } from '@/composables/useFiles'
  import { FileStatus } from '@/types/file.types'

  const route = useRoute()
  const router = useRouter()

  const {
    loading,
    error,
    getById,
    download,
    deleteFile,
  } = useFiles()

  // Estado local
  const file = ref<FileInfo | null>(null)
  const deleteDialog = ref(false)
  const snackbar = ref({
    show: false,
    message: '',
    color: 'success',
  })

  // Cargar archivo
  async function loadFile () {
    const fileId = (route.params as { id: string }).id
    if (!fileId) {
      error.value = 'ID de archivo no especificado'
      return
    }

    try {
      file.value = await getById(fileId)
    } catch (error_) {
      // Error handled by composable
    }
  }

  // Funciones de utilidad
  function getFileIcon (mimeType: string) {
    if (mimeType.startsWith('image/')) return 'mdi-file-image'
    if (mimeType.startsWith('video/')) return 'mdi-file-video'
    if (mimeType.startsWith('audio/')) return 'mdi-file-music'
    if (mimeType.includes('pdf')) return 'mdi-file-pdf-box'
    if (mimeType.includes('word')) return 'mdi-file-word'
    if (mimeType.includes('excel') || mimeType.includes('spreadsheet')) return 'mdi-file-excel'
    if (mimeType.includes('zip') || mimeType.includes('rar')) return 'mdi-folder-zip'
    return 'mdi-file-document'
  }

  function getFileColor (mimeType: string) {
    if (mimeType.startsWith('image/')) return 'blue'
    if (mimeType.startsWith('video/')) return 'purple'
    if (mimeType.startsWith('audio/')) return 'orange'
    if (mimeType.includes('pdf')) return 'red'
    if (mimeType.includes('word')) return 'blue-darken-2'
    if (mimeType.includes('excel') || mimeType.includes('spreadsheet')) return 'green'
    return 'grey'
  }

  function getStatusColor (status: FileStatus) {
    switch (status) {
      case FileStatus.AVAILABLE: {
        return 'success'
      }
      case FileStatus.UPLOADING: {
        return 'info'
      }
      case FileStatus.PROCESSING: {
        return 'warning'
      }
      case FileStatus.ERROR: {
        return 'error'
      }
      case FileStatus.DELETED: {
        return 'grey'
      }
      default: {
        return 'grey'
      }
    }
  }

  function getStatusLabel (status: FileStatus) {
    switch (status) {
      case FileStatus.AVAILABLE: {
        return 'Disponible'
      }
      case FileStatus.UPLOADING: {
        return 'Subiendo'
      }
      case FileStatus.PROCESSING: {
        return 'Procesando'
      }
      case FileStatus.ERROR: {
        return 'Error'
      }
      case FileStatus.DELETED: {
        return 'Eliminado'
      }
      default: {
        return 'Desconocido'
      }
    }
  }

  function formatFileSize (bytes: number) {
    if (bytes === 0) return '0 B'
    const k = 1024
    const sizes = ['B', 'KB', 'MB', 'GB', 'TB']
    const i = Math.floor(Math.log(bytes) / Math.log(k))
    return `${Math.round((bytes / k ** i) * 100) / 100} ${sizes[i]}`
  }

  function formatFullDate (date: string) {
    return new Date(date).toLocaleString('es-ES', {
      year: 'numeric',
      month: 'long',
      day: 'numeric',
      hour: '2-digit',
      minute: '2-digit',
      second: '2-digit',
    })
  }

  function formatRelativeTime (dateString: string): string {
    const date = new Date(dateString)
    const now = new Date()
    const diff = now.getTime() - date.getTime()
    const seconds = Math.floor(diff / 1000)
    const minutes = Math.floor(seconds / 60)
    const hours = Math.floor(minutes / 60)
    const days = Math.floor(hours / 24)

    if (days > 0) return `Hace ${days} día${days === 1 ? '' : 's'}`
    if (hours > 0) return `Hace ${hours} hora${hours === 1 ? '' : 's'}`
    if (minutes > 0) return `Hace ${minutes} minuto${minutes === 1 ? '' : 's'}`
    return 'Ahora mismo'
  }

  async function copyToClipboard (text: string) {
    try {
      await navigator.clipboard.writeText(text)
      showSnackbar('Copiado al portapapeles', 'success')
    } catch {
      showSnackbar('Error al copiar', 'error')
    }
  }

  function showSnackbar (message: string, color: string) {
    snackbar.value = {
      show: true,
      message,
      color,
    }
  }

  // Manejadores de eventos
  function goBack () {
    router.push('/files')
  }

  async function handleDownload () {
    if (file.value) {
      try {
        await download(file.value.id, file.value.name)
        showSnackbar('Descarga iniciada', 'success')
      } catch (error_) {
        showSnackbar('Error al descargar archivo', 'error')
      }
    }
  }

  function copyLink () {
    if (file.value) {
      copyToClipboard(`${window.location.origin}/file-detail/${file.value.id}`)
    }
  }

  function confirmDelete () {
    deleteDialog.value = true
  }

  async function handleDelete () {
    if (file.value) {
      try {
        await deleteFile(file.value.id)
        deleteDialog.value = false
        showSnackbar('Archivo eliminado', 'success')
        setTimeout(() => {
          router.push('/files')
        }, 1000)
      } catch (error_) {
        showSnackbar('Error al eliminar archivo', 'error')
      }
    }
  }

  // Inicialización
  onMounted(async () => {
    await loadFile()
  })
</script>

<style scoped>
  .info-item {
    padding: 12px 0;
  }

  .code-box {
    background-color: rgba(0, 0, 0, 0.05);
    padding: 4px 8px;
    border-radius: 4px;
    font-family: 'Courier New', monospace;
    font-size: 0.875rem;
    word-break: break-all;
  }

  .gap-2 {
    gap: 8px;
  }

  .bg-primary {
    background: linear-gradient(135deg, rgb(var(--v-theme-primary)) 0%, rgb(var(--v-theme-primary-darken-1)) 100%);
  }
</style>
