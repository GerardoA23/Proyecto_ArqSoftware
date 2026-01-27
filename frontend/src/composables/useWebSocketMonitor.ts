/**
 * Composable para monitorear el estado del WebSocket
 */

import { computed, onMounted, onUnmounted, ref } from 'vue'
import { websocketService } from '@/services/websocket.service'

export function useWebSocketMonitor () {
  const connected = ref(websocketService.isConnected())
  const connecting = ref(websocketService.isConnecting())
  const reconnecting = ref(false)
  const connectionLostAt = ref<Date | null>(null)
  const reconnectedAt = ref<Date | null>(null)

  let checkInterval: ReturnType<typeof setInterval> | null = null

  /**
   * Verificar estado de conexión periódicamente
   */
  function startMonitoring () {
    checkInterval = setInterval(() => {
      const wasConnected = connected.value
      const isConnected = websocketService.isConnected()
      const isConnecting = websocketService.isConnecting()

      connected.value = isConnected
      connecting.value = isConnecting

      // Detectar pérdida de conexión
      if (wasConnected && !isConnected && !isConnecting) {
        reconnecting.value = true
        connectionLostAt.value = new Date()
      }

      // Detectar reconexión exitosa
      if (!wasConnected && isConnected) {
        reconnecting.value = false
        reconnectedAt.value = new Date()
      }
    }, 1000)
  }

  /**
   * Detener monitoreo
   */
  function stopMonitoring () {
    if (checkInterval) {
      clearInterval(checkInterval)
      checkInterval = null
    }
  }

  /**
   * Estado de la conexión como texto
   */
  const connectionStatus = computed(() => {
    if (connected.value) {
      return 'connected'
    }
    if (connecting.value) {
      return 'connecting'
    }
    if (reconnecting.value) {
      return 'reconnecting'
    }
    return 'disconnected'
  })

  /**
   * Color para el indicador de estado
   */
  const statusColor = computed(() => {
    switch (connectionStatus.value) {
      case 'connected': {
        return 'success'
      }
      case 'connecting': {
        return 'info'
      }
      case 'reconnecting': {
        return 'warning'
      }
      case 'disconnected': {
        return 'error'
      }
      default: {
        return 'grey'
      }
    }
  })

  /**
   * Texto del estado
   */
  const statusText = computed(() => {
    switch (connectionStatus.value) {
      case 'connected': {
        return 'Conectado'
      }
      case 'connecting': {
        return 'Conectando...'
      }
      case 'reconnecting': {
        return 'Reconectando...'
      }
      case 'disconnected': {
        return 'Desconectado'
      }
      default: {
        return 'Desconocido'
      }
    }
  })

  /**
   * Icono del estado
   */
  const statusIcon = computed(() => {
    switch (connectionStatus.value) {
      case 'connected': {
        return 'mdi-lan-connect'
      }
      case 'connecting': {
        return 'mdi-loading'
      }
      case 'reconnecting': {
        return 'mdi-reload'
      }
      case 'disconnected': {
        return 'mdi-lan-disconnect'
      }
      default: {
        return 'mdi-help-circle'
      }
    }
  })

  // Lifecycle
  onMounted(() => {
    startMonitoring()
  })

  onUnmounted(() => {
    stopMonitoring()
  })

  return {
    // Estado
    connected,
    connecting,
    reconnecting,
    connectionLostAt,
    reconnectedAt,
    connectionStatus,
    statusColor,
    statusText,
    statusIcon,

    // Métodos
    startMonitoring,
    stopMonitoring,
  }
}
