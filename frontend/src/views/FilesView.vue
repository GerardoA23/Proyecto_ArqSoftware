<template>
  <v-container fluid>
    <v-row>
      <v-col cols="12">
        <div class="d-flex justify-space-between align-center mb-6">
          <div>
            <h1 class="text-h3 font-weight-bold">
              <v-icon class="mr-2" size="large">mdi-file-document-multiple</v-icon>
              Archivos
            </h1>
            <p class="text-body-2 text-grey mt-2">
              Gestiona tus archivos subidos
            </p>
          </div>
          <div class="d-flex gap-2">
            <v-btn
              color="primary"
              prepend-icon="mdi-refresh"
              variant="tonal"
              @click="handleRefresh"
            >
              Recargar
            </v-btn>
            <v-btn
              color="primary"
              prepend-icon="mdi-cloud-upload"
              to="/upload"
            >
              Subir Archivos
            </v-btn>
          </div>
        </div>
      </v-col>
    </v-row>

    <!-- Barra de búsqueda y filtros -->
    <v-row>
      <v-col cols="12" md="6">
        <v-text-field
          v-model="searchQuery"
          clearable
          density="comfortable"
          hide-details
          label="Buscar por nombre"
          prepend-inner-icon="mdi-magnify"
          variant="outlined"
          @click:clear="handleClearSearch"
          @keyup.enter="handleSearch"
        >
          <template #append-inner>
            <v-btn
              color="primary"
              icon="mdi-magnify"
              size="small"
              variant="text"
              @click="handleSearch"
            />
          </template>
        </v-text-field>
      </v-col>
      <v-col cols="12" md="3">
        <v-select
          v-model="selectedCategory"
          clearable
          density="comfortable"
          hide-details
          :items="categories"
          label="Categoría"
          variant="outlined"
          @update:model-value="handleFilterChange"
        />
      </v-col>
      <v-col cols="12" md="3">
        <v-select
          v-model="selectedStatus"
          clearable
          density="comfortable"
          hide-details
          :items="statusOptions"
          label="Estado"
          variant="outlined"
          @update:model-value="handleFilterChange"
        />
      </v-col>
    </v-row>

    <!-- Tabla de archivos -->
    <v-row class="mt-4">
      <v-col cols="12">
        <v-card>
          <!-- Estado de error -->
          <v-alert
            v-if="error && !loading"
            class="ma-4"
            closable
            color="error"
            icon="mdi-alert-circle"
            type="error"
            @click:close="error = null"
          >
            {{ error }}
          </v-alert>

          <!-- Tabla -->
          <v-data-table-server
            v-model:items-per-page="itemsPerPage"
            v-model:page="page"
            :headers="headers"
            :items="files"
            :items-length="totalFiles"
            :loading="loading"
            loading-text="Cargando archivos..."
            no-data-text="No hay archivos disponibles"
            @update:options="handleOptionsUpdate"
          >
            <!-- Columna Nombre -->
            <template #[`item.name`]="{ item }">
              <div class="d-flex align-center">
                <v-avatar class="mr-3" :color="getFileColor(item.mimeType)" size="32">
                  <v-icon color="white" size="16">
                    {{ getFileIcon(item.mimeType) }}
                  </v-icon>
                </v-avatar>
                <div>
                  <div class="font-weight-medium">
                    {{ item.name }}
                  </div>
                  <div class="text-caption text-grey">
                    {{ item.mimeType }}
                  </div>
                </div>
              </div>
            </template>

            <!-- Columna Tamaño -->
            <template #[`item.size`]="{ item }">
              <v-chip color="grey-lighten-1" size="small" variant="tonal">
                {{ formatFileSize(item.size) }}
              </v-chip>
            </template>

            <!-- Columna Hash -->
            <template #[`item.metadata`]="{ item }">
              <div v-if="item.metadata?.hash" class="d-flex align-center">
                <code class="text-caption text-grey">
                  {{ formatHash(item.metadata.hash) }}
                </code>
                <v-tooltip text="Copiar hash completo">
                  <template #activator="{ props }">
                    <v-btn
                      icon="mdi-content-copy"
                      size="x-small"
                      variant="text"
                      v-bind="props"
                      @click="copyHash(item.metadata.hash)"
                    />
                  </template>
                </v-tooltip>
              </div>
              <span v-else class="text-grey">—</span>
            </template>

            <!-- Columna Estado -->
            <template #[`item.status`]="{ item }">
              <v-chip
                :color="getStatusColor(item.status)"
                :prepend-icon="getStatusIcon(item.status)"
                size="small"
                variant="tonal"
              >
                {{ getStatusLabel(item.status) }}
              </v-chip>
            </template>

            <!-- Columna Fecha -->
            <template #[`item.uploadedAt`]="{ item }">
              <div>
                <div class="text-body-2">
                  {{ formatDate(item.uploadedAt) }}
                </div>
                <div class="text-caption text-grey">
                  {{ formatTime(item.uploadedAt) }}
                </div>
              </div>
            </template>

            <!-- Columna Acciones -->
            <template #[`item.actions`]="{ item }">
              <div class="d-flex gap-1">
                <v-tooltip text="Ver detalles">
                  <template #activator="{ props }">
                    <v-btn
                      icon="mdi-information-outline"
                      size="small"
                      variant="text"
                      v-bind="props"
                      @click="showDetails(item)"
                    />
                  </template>
                </v-tooltip>
                <v-tooltip text="Compartir">
                  <template #activator="{ props }">
                    <v-btn
                      color="success"
                      icon="mdi-share-variant"
                      size="small"
                      variant="text"
                      v-bind="props"
                      @click="openShareDialog(item)"
                    />
                  </template>
                </v-tooltip>
                <v-tooltip text="Descargar">
                  <template #activator="{ props }">
                    <v-btn
                      color="primary"
                      icon="mdi-download"
                      size="small"
                      variant="text"
                      v-bind="props"
                      @click="handleDownload(item)"
                    />
                  </template>
                </v-tooltip>
                <v-tooltip text="Eliminar">
                  <template #activator="{ props }">
                    <v-btn
                      color="error"
                      icon="mdi-delete"
                      size="small"
                      variant="text"
                      v-bind="props"
                      @click="confirmDelete(item)"
                    />
                  </template>
                </v-tooltip>
              </div>
            </template>

            <!-- Footer personalizado -->
            <template #bottom>
              <div class="d-flex align-center justify-space-between pa-4">
                <div class="text-caption text-grey">
                  Mostrando {{ files.length }} de {{ totalFiles }} archivos
                </div>
                <v-pagination
                  v-model="page"
                  :length="totalPages"
                  size="small"
                  :total-visible="7"
                />
              </div>
            </template>
          </v-data-table-server>
        </v-card>
      </v-col>
    </v-row>

    <!-- Dialog de detalles -->
    <v-dialog v-model="detailsDialog" max-width="700">
      <v-card v-if="selectedFile">
        <v-card-title class="d-flex align-center justify-space-between bg-primary">
          <div class="d-flex align-center">
            <v-icon class="mr-2">mdi-file-document</v-icon>
            <span>Detalles del Archivo</span>
          </div>
          <v-btn
            icon="mdi-close"
            size="small"
            variant="text"
            @click="detailsDialog = false"
          />
        </v-card-title>
        <v-divider />
        <v-card-text class="pa-6">
          <v-row dense>
            <v-col cols="12">
              <div class="d-flex align-center mb-4">
                <v-avatar :color="getFileColor(selectedFile.mimeType)" size="64">
                  <v-icon color="white" size="32">
                    {{ getFileIcon(selectedFile.mimeType) }}
                  </v-icon>
                </v-avatar>
                <div class="ml-4">
                  <div class="text-h6 font-weight-bold">
                    {{ selectedFile.name }}
                  </div>
                  <v-chip
                    class="mt-1"
                    :color="getStatusColor(selectedFile.status)"
                    size="small"
                  >
                    {{ getStatusLabel(selectedFile.status) }}
                  </v-chip>
                </div>
              </div>
            </v-col>
          </v-row>

          <v-divider class="my-4" />

          <v-list density="compact">
            <v-list-item>
              <v-list-item-title class="text-caption text-grey">
                ID
              </v-list-item-title>
              <v-list-item-subtitle class="text-body-2 font-weight-medium">
                {{ selectedFile.id }}
              </v-list-item-subtitle>
            </v-list-item>

            <v-list-item>
              <v-list-item-title class="text-caption text-grey">
                Nombre Original
              </v-list-item-title>
              <v-list-item-subtitle class="text-body-2 font-weight-medium">
                {{ selectedFile.originalName }}
              </v-list-item-subtitle>
            </v-list-item>

            <v-list-item>
              <v-list-item-title class="text-caption text-grey">
                Tipo MIME
              </v-list-item-title>
              <v-list-item-subtitle class="text-body-2 font-weight-medium">
                {{ selectedFile.mimeType }}
              </v-list-item-subtitle>
            </v-list-item>

            <v-list-item>
              <v-list-item-title class="text-caption text-grey">
                Tamaño
              </v-list-item-title>
              <v-list-item-subtitle class="text-body-2 font-weight-medium">
                {{ formatFileSize(selectedFile.size) }}
              </v-list-item-subtitle>
            </v-list-item>

            <v-list-item v-if="selectedFile.metadata?.hash">
              <v-list-item-title class="text-caption text-grey">
                Hash (Checksum)
              </v-list-item-title>
              <v-list-item-subtitle class="text-body-2 font-weight-medium d-flex align-center">
                <code class="text-caption">{{ selectedFile.metadata.hash }}</code>
                <v-btn
                  class="ml-2"
                  icon="mdi-content-copy"
                  size="x-small"
                  variant="text"
                  @click="copyHash(selectedFile.metadata.hash)"
                />
              </v-list-item-subtitle>
            </v-list-item>

            <v-list-item>
              <v-list-item-title class="text-caption text-grey">
                Subido por
              </v-list-item-title>
              <v-list-item-subtitle class="text-body-2 font-weight-medium">
                {{ selectedFile.uploadedBy }}
              </v-list-item-subtitle>
            </v-list-item>

            <v-list-item>
              <v-list-item-title class="text-caption text-grey">
                Fecha de Subida
              </v-list-item-title>
              <v-list-item-subtitle class="text-body-2 font-weight-medium">
                {{ formatFullDate(selectedFile.uploadedAt) }}
              </v-list-item-subtitle>
            </v-list-item>

            <v-list-item v-if="selectedFile.category">
              <v-list-item-title class="text-caption text-grey">
                Categoría
              </v-list-item-title>
              <v-list-item-subtitle class="text-body-2 font-weight-medium">
                {{ selectedFile.category }}
              </v-list-item-subtitle>
            </v-list-item>

            <v-list-item v-if="selectedFile.tags && selectedFile.tags.length > 0">
              <v-list-item-title class="text-caption text-grey">
                Etiquetas
              </v-list-item-title>
              <v-list-item-subtitle>
                <v-chip
                  v-for="tag in selectedFile.tags"
                  :key="tag"
                  class="mr-1 mt-1"
                  size="small"
                  variant="outlined"
                >
                  {{ tag }}
                </v-chip>
              </v-list-item-subtitle>
            </v-list-item>

            <v-list-item v-if="selectedFile.description">
              <v-list-item-title class="text-caption text-grey">
                Descripción
              </v-list-item-title>
              <v-list-item-subtitle class="text-body-2 font-weight-medium">
                {{ selectedFile.description }}
              </v-list-item-subtitle>
            </v-list-item>
          </v-list>
        </v-card-text>
        <v-divider />
        <v-card-actions>
          <v-spacer />
          <v-btn
            color="primary"
            prepend-icon="mdi-download"
            variant="flat"
            @click="handleDownload(selectedFile)"
          >
            Descargar
          </v-btn>
        </v-card-actions>
      </v-card>
    </v-dialog>

    <!-- Dialog de confirmación de eliminación -->
    <v-dialog v-model="deleteDialog" max-width="500">
      <v-card>
        <v-card-title class="text-h5 bg-error">
          <v-icon class="mr-2">mdi-alert</v-icon>
          Confirmar Eliminación
        </v-card-title>
        <v-card-text class="pt-6">
          <p class="text-body-1">
            ¿Estás seguro de que deseas eliminar el archivo?
          </p>
          <v-alert class="mt-4" color="warning" icon="mdi-alert" variant="tonal">
            <strong>{{ fileToDelete?.name }}</strong>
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

    <!-- Snackbar para mensajes -->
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

    <!-- Dialog para compartir archivo -->
    <ShareFileDialog
      v-model="shareDialogOpen"
      :file="fileToShare"
      @shared="handleFileShared"
    />
  </v-container>
</template>

<script lang="ts" setup>
  import type { FileInfo } from '@/types/file.types'
  import { onMounted, onUnmounted, ref, watch } from 'vue'
  import { useRouter } from 'vue-router'
  import { useFiles } from '@/composables/useFiles'
  import { websocketService } from '@/services/websocket.service'
  import { FileStatus } from '@/types/file.types'
  import ShareFileDialog from '@/components/files/ShareFileDialog.vue'

  const router = useRouter()

  const {
    files,
    loading,
    error,
    totalFiles,
    totalPages,
    list,
    download,
    deleteFile,
    refresh,
  } = useFiles()

  // Estado local
  const page = ref(1)
  const itemsPerPage = ref(10)
  const searchQuery = ref('')
  const selectedCategory = ref<string | null>(null)
  const selectedStatus = ref<FileStatus | null>(null)
  const detailsDialog = ref(false)
  const deleteDialog = ref(false)
  const selectedFile = ref<FileInfo | null>(null)
  const fileToDelete = ref<FileInfo | null>(null)
  const shareDialogOpen = ref(false)
  const fileToShare = ref<FileInfo | null>(null)
  const snackbar = ref({
    show: false,
    message: '',
    color: 'success',
  })

  // Opciones
  const categories = [
    'Documentos',
    'Imágenes',
    'Videos',
    'Audio',
    'Archivos',
    'Otros',
  ]

  const statusOptions = [
    { title: 'Subiendo', value: FileStatus.UPLOADING },
    { title: 'Procesando', value: FileStatus.PROCESSING },
    { title: 'Disponible', value: FileStatus.AVAILABLE },
    { title: 'Error', value: FileStatus.ERROR },
    { title: 'Eliminado', value: FileStatus.DELETED },
  ]

  // Headers de la tabla
  const headers = [
    { title: 'Nombre', key: 'name', sortable: true, width: '30%' },
    { title: 'Tamaño', key: 'size', sortable: true, align: 'center' as const },
    { title: 'Hash', key: 'metadata', sortable: false, align: 'center' as const },
    { title: 'Estado', key: 'status', sortable: true, align: 'center' as const },
    { title: 'Fecha', key: 'uploadedAt', sortable: true, align: 'center' as const },
    { title: 'Acciones', key: 'actions', sortable: false, align: 'center' as const, width: '150px' },
  ]

  // Funciones de utilidad
  function getFileIcon (mimeType: string) {
    if (!mimeType) {
      return 'mdi-file-document'
    }
    if (mimeType.startsWith('image/')) {
      return 'mdi-file-image'
    }
    if (mimeType.startsWith('video/')) {
      return 'mdi-file-video'
    }
    if (mimeType.startsWith('audio/')) {
      return 'mdi-file-music'
    }
    if (mimeType.includes('pdf')) {
      return 'mdi-file-pdf-box'
    }
    if (mimeType.includes('word')) {
      return 'mdi-file-word'
    }
    if (mimeType.includes('excel') || mimeType.includes('spreadsheet')) {
      return 'mdi-file-excel'
    }
    if (mimeType.includes('zip') || mimeType.includes('rar')) {
      return 'mdi-folder-zip'
    }
    return 'mdi-file-document'
  }

  function getFileColor (mimeType: string) {
    if (!mimeType) {
      return 'grey'
    }
    if (mimeType.startsWith('image/')) {
      return 'blue'
    }
    if (mimeType.startsWith('video/')) {
      return 'purple'
    }
    if (mimeType.startsWith('audio/')) {
      return 'orange'
    }
    if (mimeType.includes('pdf')) {
      return 'red'
    }
    if (mimeType.includes('word')) {
      return 'blue-darken-2'
    }
    if (mimeType.includes('excel') || mimeType.includes('spreadsheet')) {
      return 'green'
    }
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

  function getStatusIcon (status: FileStatus) {
    switch (status) {
      case FileStatus.AVAILABLE: {
        return 'mdi-check-circle'
      }
      case FileStatus.UPLOADING: {
        return 'mdi-upload'
      }
      case FileStatus.PROCESSING: {
        return 'mdi-cog'
      }
      case FileStatus.ERROR: {
        return 'mdi-alert-circle'
      }
      case FileStatus.DELETED: {
        return 'mdi-delete'
      }
      default: {
        return 'mdi-help-circle'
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
    if (bytes === 0) {
      return '0 B'
    }
    const k = 1024
    const sizes = ['B', 'KB', 'MB', 'GB', 'TB']
    const i = Math.floor(Math.log(bytes) / Math.log(k))
    return `${Math.round((bytes / k ** i) * 100) / 100} ${sizes[i]}`
  }

  function formatHash (hash: string) {
    return hash.length > 16 ? `${hash.slice(0, 8)}...${hash.slice(-8)}` : hash
  }

  function formatDate (date: string) {
    return new Date(date).toLocaleDateString('es-ES', {
      year: 'numeric',
      month: 'short',
      day: 'numeric',
    })
  }

  function formatTime (date: string) {
    return new Date(date).toLocaleTimeString('es-ES', {
      hour: '2-digit',
      minute: '2-digit',
    })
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

  async function copyHash (hash: string) {
    try {
      await navigator.clipboard.writeText(hash)
      showSnackbar('Hash copiado al portapapeles', 'success')
    } catch {
      showSnackbar('Error al copiar hash', 'error')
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
  async function loadFiles () {
    await list({
      page: page.value,
      limit: itemsPerPage.value,
      sort: {
        field: 'uploadedAt',
        order: 'desc',
      },
      filters: {
        search: searchQuery.value || undefined,
        category: selectedCategory.value || undefined,
        status: selectedStatus.value || undefined,
      },
    })
  }

  async function handleSearch () {
    page.value = 1
    await loadFiles()
  }

  async function handleClearSearch () {
    searchQuery.value = ''
    selectedCategory.value = null
    selectedStatus.value = null
    page.value = 1
    await loadFiles()
  }

  async function handleFilterChange () {
    page.value = 1
    await loadFiles()
  }

  async function handleOptionsUpdate () {
    await loadFiles()
  }

  async function handleRefresh () {
    await refresh({
      page: page.value,
      limit: itemsPerPage.value,
      sort: {
        field: 'uploadedAt',
        order: 'desc',
      },
      filters: {
        search: searchQuery.value || undefined,
        category: selectedCategory.value || undefined,
        status: selectedStatus.value || undefined,
      },
    })
    showSnackbar('Lista actualizada', 'success')
  }

  function showDetails (file: FileInfo) {
    // Redirigir a la página de detalle
    router.push(`/file-detail/${file.id}`)
  }

  async function handleDownload (file: FileInfo) {
    try {
      await download(file.id, file.name)
    } catch (error_) {
      // Error handled by composable
    }
  }

  function confirmDelete (file: FileInfo) {
    fileToDelete.value = file
    deleteDialog.value = true
  }

  async function handleDelete () {
    if (fileToDelete.value) {
      try {
        await deleteFile(fileToDelete.value.id)
        deleteDialog.value = false
        fileToDelete.value = null
        await loadFiles()
      } catch (error_) {
        // Error handled by composable
      }
    }
  }

  // Función para abrir el diálogo de compartir
  function openShareDialog (file: FileInfo) {
    fileToShare.value = file
    shareDialogOpen.value = true
  }

  // Función para manejar el evento de archivo compartido
  function handleFileShared (recipientUsernames: string[]) {
    showSnackbar(
      `Archivo compartido exitosamente con ${recipientUsernames.length} usuario(s)`,
      'success'
    )
    // Opcional: recargar la lista de archivos
    // loadFiles()
  }

  // Watchers
  watch(page, async () => {
    await loadFiles()
  })

  watch(itemsPerPage, async () => {
    page.value = 1
    await loadFiles()
  })

  // Inicialización
  onMounted(async () => {
    await loadFiles()

    if (websocketService.isConnected()) {
      websocketService.subscribe('/topic/file/notifications', notification => {
        if (notification.type && notification.type.startsWith('FILE_')) {
          loadFiles()
        }
      })

      // También suscribirse a notificaciones personales
      websocketService.subscribe('/user/queue/notifications', notification => {
        if (notification.type === 'FILE_UPLOADED' ||
          notification.type === 'FILE_PROCESSED' ||
          notification.type === 'FILE_PROCESSING_COMPLETE') {
          loadFiles()
        }
      })
    }
  })

  onUnmounted(() => {
    // Desuscribirse al desmontar el componente
    if (websocketService.isConnected()) {
      websocketService.unsubscribe('/topic/file/notifications')
      websocketService.unsubscribe('/user/queue/notifications')
    }
  })
</script>

<style scoped>
  code {
    background-color: rgba(0, 0, 0, 0.05);
    padding: 2px 6px;
    border-radius: 4px;
    font-family: 'Courier New', monospace;
  }

  .gap-2 {
    gap: 8px;
  }
</style>
