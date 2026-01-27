<template>
  <v-container fluid>
    <v-row>
      <v-col cols="12">
        <div class="d-flex justify-space-between align-center mb-6">
          <div>
            <h1 class="text-h3 font-weight-bold">
              <v-icon class="mr-2" size="large">mdi-view-dashboard</v-icon>
              Dashboard
            </h1>
            <p class="text-body-2 text-grey mt-2">
              Estadísticas de tus archivos en tiempo real
            </p>
          </div>
          <div class="d-flex gap-2 align-center">
            <v-chip
              :color="wsConnected ? 'success' : 'error'"
              :prepend-icon="wsConnected ? 'mdi-wifi' : 'mdi-wifi-off'"
              size="small"
              variant="tonal"
            >
              {{ wsConnected ? 'Conectado' : 'Desconectado' }}
            </v-chip>
            <v-btn
              color="primary"
              :disabled="loading"
              :loading="loading"
              prepend-icon="mdi-refresh"
              variant="tonal"
              @click="handleRefresh"
            >
              Actualizar
            </v-btn>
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

    <!-- Tarjetas de estadísticas principales -->
    <v-row>
      <!-- Total de Archivos -->
      <v-col cols="12" md="3" sm="6">
        <v-card class="stat-card" elevation="2">
          <v-card-text>
            <div class="d-flex justify-space-between align-center">
              <div>
                <div class="text-caption text-grey mb-2">
                  Total de Archivos
                </div>
                <div class="text-h4 font-weight-bold">
                  <transition mode="out-in" name="fade">
                    <span :key="stats?.totalFiles || 0">
                      {{ formatNumber(stats?.totalFiles || 0) }}
                    </span>
                  </transition>
                </div>
                <div class="text-caption text-success mt-1">
                  <v-icon size="x-small">mdi-arrow-up</v-icon>
                  {{ stats?.recentUploads || 0 }} recientes
                </div>
              </div>
              <v-avatar color="primary" size="64" variant="tonal">
                <v-icon color="primary" size="32">mdi-file-document-multiple</v-icon>
              </v-avatar>
            </div>
          </v-card-text>
        </v-card>
      </v-col>

      <!-- Archivos Procesados -->
      <v-col cols="12" md="3" sm="6">
        <v-card class="stat-card" elevation="2">
          <v-card-text>
            <div class="d-flex justify-space-between align-center">
              <div>
                <div class="text-caption text-grey mb-2">
                  Archivos Procesados
                </div>
                <div class="text-h4 font-weight-bold">
                  <transition mode="out-in" name="fade">
                    <span :key="processedCount">
                      {{ formatNumber(processedCount) }}
                    </span>
                  </transition>
                </div>
                <div class="text-caption text-info mt-1">
                  <v-icon size="x-small">mdi-check-circle</v-icon>
                  {{ processedPercentage }}% del total
                </div>
              </div>
              <v-avatar color="success" size="64" variant="tonal">
                <v-icon color="success" size="32">mdi-check-circle</v-icon>
              </v-avatar>
            </div>
          </v-card-text>
        </v-card>
      </v-col>

      <!-- Archivos con Error -->
      <v-col cols="12" md="3" sm="6">
        <v-card class="stat-card" elevation="2">
          <v-card-text>
            <div class="d-flex justify-space-between align-center">
              <div>
                <div class="text-caption text-grey mb-2">
                  Archivos con Error
                </div>
                <div class="text-h4 font-weight-bold">
                  <transition mode="out-in" name="fade">
                    <span :key="errorCount">
                      {{ formatNumber(errorCount) }}
                    </span>
                  </transition>
                </div>
                <div class="text-caption text-error mt-1">
                  <v-icon size="x-small">mdi-alert-circle</v-icon>
                  {{ errorPercentage }}% del total
                </div>
              </div>
              <v-avatar color="error" size="64" variant="tonal">
                <v-icon color="error" size="32">mdi-alert-circle</v-icon>
              </v-avatar>
            </div>
          </v-card-text>
        </v-card>
      </v-col>

      <!-- Espacio Usado -->
      <v-col cols="12" md="3" sm="6">
        <v-card class="stat-card" elevation="2">
          <v-card-text>
            <div class="d-flex justify-space-between align-center">
              <div>
                <div class="text-caption text-grey mb-2">
                  Espacio Usado
                </div>
                <div class="text-h4 font-weight-bold">
                  <transition mode="out-in" name="fade">
                    <span :key="stats?.totalSize || 0">
                      {{ formatFileSize(stats?.totalSize || 0) }}
                    </span>
                  </transition>
                </div>
                <div class="text-caption text-warning mt-1">
                  <v-icon size="x-small">mdi-database</v-icon>
                  {{ fileCountBySize }}
                </div>
              </div>
              <v-avatar color="warning" size="64" variant="tonal">
                <v-icon color="warning" size="32">mdi-harddisk</v-icon>
              </v-avatar>
            </div>
          </v-card-text>
        </v-card>
      </v-col>
    </v-row>

    <!-- Tarjetas de información adicional -->
    <v-row>
      <!-- Archivos por Estado -->
      <v-col cols="12" md="6">
        <v-card elevation="2">
          <v-card-title class="d-flex align-center justify-space-between">
            <div class="d-flex align-center">
              <v-icon class="mr-2">mdi-chart-pie</v-icon>
              <span>Archivos por Estado</span>
            </div>
            <v-chip color="primary" size="small" variant="tonal">
              {{ stats?.totalFiles || 0 }} total
            </v-chip>
          </v-card-title>
          <v-divider />
          <v-card-text>
            <v-list v-if="stats?.byStatus && Object.keys(stats.byStatus).length > 0" density="compact">
              <v-list-item
                v-for="(count, status) in stats.byStatus"
                :key="status"
              >
                <template #prepend>
                  <v-avatar :color="getStatusColor(status)" size="32" variant="tonal">
                    <v-icon :color="getStatusColor(status)" size="16">
                      {{ getStatusIcon(status) }}
                    </v-icon>
                  </v-avatar>
                </template>
                <v-list-item-title class="font-weight-medium">
                  {{ getStatusLabel(status) }}
                </v-list-item-title>
                <template #append>
                  <v-chip :color="getStatusColor(status)" size="small" variant="tonal">
                    {{ count }}
                  </v-chip>
                </template>
              </v-list-item>
            </v-list>
            <div v-else class="text-center py-8 text-grey">
              No hay datos disponibles
            </div>
          </v-card-text>
        </v-card>
      </v-col>

      <!-- Archivos por Tipo -->
      <v-col cols="12" md="6">
        <v-card elevation="2">
          <v-card-title class="d-flex align-center justify-space-between">
            <div class="d-flex align-center">
              <v-icon class="mr-2">mdi-file-multiple</v-icon>
              <span>Archivos por Tipo MIME</span>
            </div>
            <v-chip color="primary" size="small" variant="tonal">
              {{ mimeTypeCount }} tipos
            </v-chip>
          </v-card-title>
          <v-divider />
          <v-card-text>
            <v-list v-if="stats?.byMimeType && Object.keys(stats.byMimeType).length > 0" density="compact">
              <v-list-item
                v-for="(count, mimeType) in topMimeTypes"
                :key="mimeType"
              >
                <template #prepend>
                  <v-avatar :color="getFileColor(mimeType)" size="32" variant="tonal">
                    <v-icon :color="getFileColor(mimeType)" size="16">
                      {{ getFileIcon(mimeType) }}
                    </v-icon>
                  </v-avatar>
                </template>
                <v-list-item-title class="font-weight-medium">
                  {{ formatMimeType(mimeType) }}
                </v-list-item-title>
                <template #append>
                  <v-chip :color="getFileColor(mimeType)" size="small" variant="tonal">
                    {{ count }}
                  </v-chip>
                </template>
              </v-list-item>
            </v-list>
            <div v-else class="text-center py-8 text-grey">
              No hay datos disponibles
            </div>
          </v-card-text>
        </v-card>
      </v-col>
    </v-row>

    <!-- Archivos por Categoría -->
    <v-row>
      <v-col cols="12">
        <v-card elevation="2">
          <v-card-title class="d-flex align-center justify-space-between">
            <div class="d-flex align-center">
              <v-icon class="mr-2">mdi-tag-multiple</v-icon>
              <span>Archivos por Categoría</span>
            </div>
            <v-chip color="primary" size="small" variant="tonal">
              {{ categoryCount }} categorías
            </v-chip>
          </v-card-title>
          <v-divider />
          <v-card-text>
            <v-row v-if="stats?.byCategory && Object.keys(stats.byCategory).length > 0">
              <v-col
                v-for="(count, category) in stats.byCategory"
                :key="category"
                cols="12"
                md="3"
                sm="6"
              >
                <v-card class="category-card" variant="outlined">
                  <v-card-text class="text-center">
                    <v-avatar color="primary" size="48" variant="tonal">
                      <v-icon color="primary" size="24">
                        {{ getCategoryIcon(category) }}
                      </v-icon>
                    </v-avatar>
                    <div class="text-h5 font-weight-bold mt-3">
                      {{ count }}
                    </div>
                    <div class="text-caption text-grey mt-1">
                      {{ category }}
                    </div>
                  </v-card-text>
                </v-card>
              </v-col>
            </v-row>
            <div v-else class="text-center py-8 text-grey">
              No hay datos disponibles
            </div>
          </v-card-text>
        </v-card>
      </v-col>
    </v-row>

    <!-- Actividad Reciente -->
    <v-row>
      <v-col cols="12">
        <v-card elevation="2">
          <v-card-title class="d-flex align-center justify-space-between">
            <div class="d-flex align-center">
              <v-icon class="mr-2">mdi-clock-outline</v-icon>
              <span>Actividad Reciente</span>
            </div>
            <v-btn
              color="primary"
              prepend-icon="mdi-eye"
              size="small"
              to="/files"
              variant="text"
            >
              Ver Todos
            </v-btn>
          </v-card-title>
          <v-divider />
          <v-card-text>
            <v-list v-if="recentFiles.length > 0" lines="two">
              <v-list-item
                v-for="file in recentFiles"
                :key="file.id"
              >
                <template #prepend>
                  <v-avatar :color="getFileColor(file.mimeType)" size="40" variant="tonal">
                    <v-icon :color="getFileColor(file.mimeType)" size="20">
                      {{ getFileIcon(file.mimeType) }}
                    </v-icon>
                  </v-avatar>
                </template>

                <v-list-item-title class="font-weight-medium">
                  {{ file.name }}
                </v-list-item-title>
                <v-list-item-subtitle>
                  {{ formatFileSize(file.size) }} • {{ formatRelativeTime(file.uploadedAt) }}
                </v-list-item-subtitle>

                <template #append>
                  <v-chip
                    :color="getStatusColor(file.status)"
                    size="small"
                    variant="tonal"
                  >
                    {{ getStatusLabel(file.status) }}
                  </v-chip>
                </template>
              </v-list-item>
            </v-list>
            <div v-else class="text-center py-8 text-grey">
              <v-icon color="grey-lighten-1" size="64">mdi-file-document-outline</v-icon>
              <div class="text-body-1 mt-4">
                No hay archivos recientes
              </div>
              <v-btn
                class="mt-4"
                color="primary"
                prepend-icon="mdi-cloud-upload"
                to="/upload"
                variant="tonal"
              >
                Subir Archivo
              </v-btn>
            </div>
          </v-card-text>
        </v-card>
      </v-col>
    </v-row>
  </v-container>
</template>

<script lang="ts" setup>
  import type { FileInfo } from '@/types/file.types'
  import { computed, onBeforeUnmount, onMounted, ref, watch } from 'vue'
  import { useFiles } from '@/composables/useFiles'
  import { websocketService } from '@/services/websocket.service'
  import { FileStatus } from '@/types/file.types'
  import { MessageType } from '@/types/websocket.types'

  const {
    files,
    stats,
    loading,
    error,
    list,
    loadStats,
  } = useFiles()

  // Estado local - computed reactivo basado en el servicio real
  const wsConnected = computed(() => websocketService.isConnected())
  const recentFiles = ref<FileInfo[]>([])

  // Computed para estadísticas
  const processedCount = computed(() => {
    return stats.value?.byStatus?.available || 0
  })

  const errorCount = computed(() => {
    return stats.value?.byStatus?.error || 0
  })

  const processedPercentage = computed(() => {
    const total = stats.value?.totalFiles || 0
    if (total === 0) {
      return 0
    }
    return Math.round((processedCount.value / total) * 100)
  })

  const errorPercentage = computed(() => {
    const total = stats.value?.totalFiles || 0
    if (total === 0) {
      return 0
    }
    return Math.round((errorCount.value / total) * 100)
  })

  const fileCountBySize = computed(() => {
    const total = stats.value?.totalFiles || 0
    const size = stats.value?.totalSize || 0
    if (total === 0) {
      return 'Sin archivos'
    }
    const avgSize = size / total
    return `~${formatFileSize(avgSize)} promedio`
  })

  const mimeTypeCount = computed(() => {
    return Object.keys(stats.value?.byMimeType || {}).length
  })

  const categoryCount = computed(() => {
    return Object.keys(stats.value?.byCategory || {}).length
  })

  const topMimeTypes = computed(() => {
    if (!stats.value?.byMimeType) {
      return {}
    }

    // Ordenar por cantidad y tomar top 5
    // eslint-disable-next-line
    const sorted = [...Object.entries(stats.value.byMimeType)].sort(
      ([, a]: [string, number], [, b]: [string, number]) => (b as number) - (a as number),
    )
    return sorted
      .slice(0, 5)
      .reduce((acc: Record<string, number>, [key, value]: [string, number]) => {
        acc[key] = value
        return acc
      }, {} as Record<string, number>)
  })

  // Funciones de utilidad
  function formatNumber (num: number): string {
    return new Intl.NumberFormat('es-ES').format(num)
  }

  function formatFileSize (bytes: number): string {
    if (bytes === 0) {
      return '0 B'
    }
    const k = 1024
    const sizes = ['B', 'KB', 'MB', 'GB', 'TB']
    const i = Math.floor(Math.log(bytes) / Math.log(k))
    return `${Math.round((bytes / k ** i) * 100) / 100} ${sizes[i]}`
  }

  function formatRelativeTime (dateString: string): string {
    const date = new Date(dateString)
    const now = new Date()
    const diff = now.getTime() - date.getTime()
    const seconds = Math.floor(diff / 1000)
    const minutes = Math.floor(seconds / 60)
    const hours = Math.floor(minutes / 60)
    const days = Math.floor(hours / 24)

    if (days > 0) {
      return `Hace ${days} día${days === 1 ? '' : 's'}`
    }
    if (hours > 0) {
      return `Hace ${hours} hora${hours === 1 ? '' : 's'}`
    }
    if (minutes > 0) {
      return `Hace ${minutes} minuto${minutes === 1 ? '' : 's'}`
    }
    return 'Ahora mismo'
  }

  function formatMimeType (mimeType: string): string {
    const parts = mimeType.split('/')
    if (parts.length === 2) {
      return `${parts[0]}/${parts[1]}`
    }
    return mimeType
  }

  function getStatusColor (status: string): string {
    switch (status) {
      case FileStatus.AVAILABLE:
      case 'available':
      case 'AVAILABLE': {
        return 'success'
      }
      case FileStatus.PENDING:
      case 'pending':
      case 'PENDING': {
        return 'warning'
      }
      case FileStatus.UPLOADING:
      case 'uploading':
      case 'UPLOADING': {
        return 'info'
      }
      case FileStatus.PROCESSING:
      case 'processing':
      case 'PROCESSING': {
        return 'warning'
      }
      case FileStatus.ERROR:
      case 'error':
      case 'ERROR': {
        return 'error'
      }
      case FileStatus.DELETED:
      case 'deleted':
      case 'DELETED': {
        return 'grey'
      }
      default: {
        return 'grey'
      }
    }
  }

  function getStatusIcon (status: string): string {
    switch (status) {
      case FileStatus.AVAILABLE:
      case 'available':
      case 'AVAILABLE': {
        return 'mdi-check-circle'
      }
      case FileStatus.PENDING:
      case 'pending':
      case 'PENDING': {
        return 'mdi-clock-outline'
      }
      case FileStatus.UPLOADING:
      case 'uploading':
      case 'UPLOADING': {
        return 'mdi-upload'
      }
      case FileStatus.PROCESSING:
      case 'processing':
      case 'PROCESSING': {
        return 'mdi-cog'
      }
      case FileStatus.ERROR:
      case 'error':
      case 'ERROR': {
        return 'mdi-alert-circle'
      }
      case FileStatus.DELETED:
      case 'deleted':
      case 'DELETED': {
        return 'mdi-delete'
      }
      default: {
        return 'mdi-help-circle'
      }
    }
  }

  function getStatusLabel (status: string): string {
    switch (status) {
      case FileStatus.AVAILABLE:
      case 'available':
      case 'AVAILABLE': {
        return 'Procesado'
      }
      case FileStatus.PENDING:
      case 'pending':
      case 'PENDING': {
        return 'Procesando'
      }
      case FileStatus.UPLOADING:
      case 'uploading':
      case 'UPLOADING': {
        return 'Subiendo'
      }
      case FileStatus.PROCESSING:
      case 'processing':
      case 'PROCESSING': {
        return 'Procesando'
      }
      case FileStatus.ERROR:
      case 'error':
      case 'ERROR': {
        return 'Error'
      }
      case FileStatus.DELETED:
      case 'deleted':
      case 'DELETED': {
        return 'Eliminado'
      }
      default: {
        return 'Desconocido'
      }
    }
  }

  function getFileIcon (mimeType: string): string {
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

  function getFileColor (mimeType: string): string {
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

  function getCategoryIcon (category: string): string {
    const categoryLower = category.toLowerCase()
    if (categoryLower.includes('documento')) {
      return 'mdi-file-document'
    }
    if (categoryLower.includes('imagen')) {
      return 'mdi-image'
    }
    if (categoryLower.includes('video')) {
      return 'mdi-video'
    }
    if (categoryLower.includes('audio')) {
      return 'mdi-music'
    }
    if (categoryLower.includes('archivo')) {
      return 'mdi-archive'
    }
    return 'mdi-folder'
  }

  // Manejadores de eventos
  async function loadData () {
    try {
      await Promise.all([
        loadStats(),
        list({ page: 1, limit: 5, sort: { field: 'uploadedAt', order: 'desc' } }),
      ])
      recentFiles.value = files.value.slice(0, 5)
    } catch (error_) {
      // Error handled by composables
    }
  }

  async function handleRefresh () {
    await loadData()
  }

  // WebSocket handlers
  let notificationSubscriptionId: string | null = null

  function handleWebSocketMessage (notification: any) {
    if (notification.type && notification.type.startsWith('FILE_')) {
      loadData()
    }
  }

  function setupWebSocket () {
    // Suscribirse a las notificaciones broadcast de archivos
    if (wsConnected.value) {
      notificationSubscriptionId = websocketService.subscribe('/topic/file/notifications', handleWebSocketMessage)
    }
  }

  function cleanupWebSocket () {
    // Desuscribirse de las notificaciones
    if (notificationSubscriptionId) {
      websocketService.unsubscribe('/topic/file/notifications')
      notificationSubscriptionId = null
    }
  }

  // Watcher para recargar datos cuando el WebSocket se conecte
  watch(wsConnected, connected => {
    if (connected) {
      loadData()
      // Suscribirse a las actualizaciones
      if (!notificationSubscriptionId) {
        notificationSubscriptionId = websocketService.subscribe('/topic/file/notifications', handleWebSocketMessage)
      }
    } else {
      // Limpiar suscripción si se desconecta
      if (notificationSubscriptionId) {
        notificationSubscriptionId = null
      }
    }
  })

  // Lifecycle
  onMounted(async () => {
    await loadData()
    setupWebSocket()
  })

  onBeforeUnmount(() => {
    cleanupWebSocket()
  })
</script>

<style scoped>
  .stat-card {
    transition: transform 0.2s ease, box-shadow 0.2s ease;
  }

  .stat-card:hover {
    transform: translateY(-4px);
    box-shadow: 0 8px 16px rgba(0, 0, 0, 0.1) !important;
  }

  .category-card {
    transition: all 0.2s ease;
  }

  .category-card:hover {
    transform: scale(1.05);
    border-color: rgb(var(--v-theme-primary)) !important;
  }

  .fade-enter-active,
  .fade-leave-active {
    transition: opacity 0.3s ease;
  }

  .fade-enter-from,
  .fade-leave-to {
    opacity: 0;
  }

  .gap-2 {
    gap: 8px;
  }
</style>
