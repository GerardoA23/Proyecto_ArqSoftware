/**
 * Vue Composable for WebSocket (STOMP)
 */

import { onMounted, onUnmounted, ref } from 'vue'
import { type MessageHandler, websocketService } from '@/services/websocket.service'
import { useAuthStore } from '@/stores/auth.store'

export function useWebSocket () {
  const authStore = useAuthStore()

  const connected = ref(false)
  const connecting = ref(false)
  const error = ref<string | null>(null)

  /**
   * Conectar al WebSocket
   */
  async function connect () {
    if (websocketService.isConnected()) {
      connected.value = true
      return
    }

    if (connecting.value) {
      return
    }

    connecting.value = true
    error.value = null

    try {
      // Usar token de autenticación si está disponible
      const token = authStore.token || undefined
      await websocketService.connect(token)
      connected.value = true
    } catch (error_: any) {
      error.value = error_.message || 'Error al conectar WebSocket'
      connected.value = false
      throw error_
    } finally {
      connecting.value = false
    }
  }

  /**
   * Desconectar del WebSocket
   */
  async function disconnect () {
    try {
      await websocketService.disconnect()
      connected.value = false
    } catch (error_: any) {
      // Silently fail
    }
  }

  /**
   * Suscribirse a un topic/queue
   */
  function subscribe (destination: string, callback: MessageHandler) {
    if (!websocketService.isConnected()) {
      return null
    }

    return websocketService.subscribe(destination, callback)
  }

  /**
   * Desuscribirse de un topic/queue
   */
  function unsubscribe (destination: string) {
    websocketService.unsubscribe(destination)
  }

  /**
   * Enviar mensaje
   */
  function send (destination: string, body: any, headers?: Record<string, string>) {
    if (!websocketService.isConnected()) {
      throw new Error('WebSocket not connected')
    }

    websocketService.send(destination, body, headers)
  }

  /**
   * Enviar y esperar respuesta
   */
  async function sendWithResponse (
    destination: string,
    responseDestination: string,
    body: any,
    timeout?: number,
  ): Promise<any> {
    if (!websocketService.isConnected()) {
      throw new Error('WebSocket not connected')
    }

    return websocketService.sendWithResponse(destination, responseDestination, body, timeout)
  }

  return {
    // Estado
    connected,
    connecting,
    error,

    // Métodos
    connect,
    disconnect,
    subscribe,
    unsubscribe,
    send,
    sendWithResponse,
  }
}

/**
 * Composable con auto-conexión/desconexión
 */
export function useWebSocketAuto () {
  const ws = useWebSocket()

  onMounted(async () => {
    try {
      await ws.connect()
    } catch (error) {
      // Silently fail - will retry
    }
  })

  onUnmounted(async () => {
    await ws.disconnect()
  })

  return ws
}
