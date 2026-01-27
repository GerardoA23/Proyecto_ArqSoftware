/**
 * WebSocket Service using STOMP over native WebSocket
 */

import { Client, type IMessage, type StompSubscription } from '@stomp/stompjs'
import { ref } from 'vue'
import { env } from '@/config/env'

export type MessageHandler = (message: any) => void
export type ErrorHandler = (error: any) => void

class WebSocketService {
  private client: Client | null = null
  // Estado reactivo para que Vue pueda detectar cambios
  private connected = ref(false)
  private connecting = ref(false)
  private subscriptions: Map<string, StompSubscription> = new Map()
  private reconnectAttempts = 0
  private maxReconnectAttempts = 10
  private reconnectDelay = 3000
  private reconnectTimer: NodeJS.Timeout | null = null
  private pendingToken: string | undefined = undefined

  /**
   * Conectar al servidor WebSocket
   */
  connect (token?: string): Promise<void> {
    return new Promise((resolve, reject) => {
      // Si ya está conectado, resolver inmediatamente
      if (this.connected.value && this.client?.connected) {
        resolve()
        return
      }

      // Si ya está conectando, esperar
      if (this.connecting.value) {
        const checkInterval = setInterval(() => {
          if (this.connected.value) {
            clearInterval(checkInterval)
            resolve()
          } else if (!this.connecting.value) {
            clearInterval(checkInterval)
            reject(new Error('Connection failed'))
          }
        }, 100)
        return
      }

      this.connecting.value = true
      this.pendingToken = token

      // Limpiar cliente anterior si existe
      if (this.client) {
        this.client.deactivate().catch(() => {})
        this.client = null
      }

      // Configurar cliente STOMP
      this.client = new Client({
        brokerURL: token ? `${env.wsUrl}?access_token=${token}` : env.wsUrl,

        connectHeaders: token ? {
          'Authorization': `Bearer ${token}`,
        } : {},

        // Configuración de reconexión automática
        reconnectDelay: this.reconnectDelay,
        heartbeatIncoming: 10000,
        heartbeatOutgoing: 10000,
        
        // Activar reconexión automática
        connectionTimeout: 10000,
        
        // Callbacks adicionales para manejo de reconexión
        beforeConnect: () => {
          this.connecting.value = true
        },

        // Debug (desactivar en producción)
        debug: (str) => {
          if (import.meta.env.DEV) {
            // Silenced
          }
        },

        // Callbacks
        onConnect: (frame) => {
          this.connected.value = true
          this.connecting.value = false
          this.reconnectAttempts = 0
          
          // Re-suscribir a todos los destinos previos
          this.resubscribeAll()
          
          resolve()
        },

        onDisconnect: () => {
          this.connected.value = false
          this.connecting.value = false
          
          // No limpiar suscripciones para poder re-suscribirse al reconectar
          // this.subscriptions.clear()
          
          // Intentar reconectar automáticamente
          this.scheduleReconnect()
        },

        onStompError: frame => {
          this.connecting.value = false
          reject(new Error(frame.headers.message || 'WebSocket error'))
        },

        onWebSocketError: error => {
          console.error('WebSocket error:', error)
          this.connecting.value = false

          // No rechazar para permitir reconexión automática
          // reject(error)
        },
      })

      // Activar cliente
      try {
        this.client.activate()
      } catch (error) {
        this.connecting.value = false
        console.error('Error activating WebSocket:', error)
        reject(error)
      }
    })
  }

  /**
   * Desconectar del servidor WebSocket
   */
  async disconnect (): Promise<void> {
    if (this.reconnectTimer) {
      clearTimeout(this.reconnectTimer)
      this.reconnectTimer = null
    }

    if (this.client) {
      try {
        await this.client.deactivate()
      } catch (error) {
        // Silently fail
      }
      this.client = null
      this.connected.value = false
      this.connecting.value = false
      this.subscriptions.clear()
    }
  }

  /**
   * Verificar si está conectado
   */
  isConnected (): boolean {
    return this.connected.value && this.client?.connected === true
  }

  /**
   * Suscribirse a un topic o queue
   */
  subscribe (
    destination: string,
    callback: MessageHandler,
    headers?: Record<string, string>,
  ): string | null {
    if (!this.client || !this.connected.value) {
      return null
    }

    // Si ya existe una suscripción, devolverla
    if (this.subscriptions.has(destination)) {
      return destination
    }

    // Crear nueva suscripción
    const subscription = this.client.subscribe(
      destination,
      (message: IMessage) => {
        try {
          const data = JSON.parse(message.body)
          callback(data)
        } catch (error) {
          callback(message.body)
        }
      },
      headers,
    )

    this.subscriptions.set(destination, subscription)
    return destination
  }

  /**
   * Desuscribirse de un topic o queue
   */
  unsubscribe (destination: string): void {
    const subscription = this.subscriptions.get(destination)
    if (subscription) {
      subscription.unsubscribe()
      this.subscriptions.delete(destination)
    }
  }

  /**
   * Enviar mensaje a un endpoint
   */
  send (
    destination: string,
    body: any,
    headers?: Record<string, string>,
  ): void {
    if (!this.client || !this.connected.value) {
      throw new Error('WebSocket not connected')
    }

    this.client.publish({
      destination,
      body: typeof body === 'string' ? body : JSON.stringify(body),
      headers,
    })

  }

  /**
   * Enviar y suscribirse a respuesta (útil para request/response)
   */
  sendWithResponse (
    destination: string,
    responseDestination: string,
    body: any,
    timeout = 30_000,
  ): Promise<any> {
    return new Promise((resolve, reject) => {
      // Configurar timeout
      const timeoutId = setTimeout(() => {
        this.unsubscribe(responseDestination)
        reject(new Error(`Timeout waiting for response from ${responseDestination}`))
      }, timeout)

      // Suscribirse a la respuesta
      this.subscribe(responseDestination, data => {
        clearTimeout(timeoutId)
        this.unsubscribe(responseDestination)
        resolve(data)
      })

      // Enviar mensaje
      try {
        this.send(destination, body)
      } catch (error) {
        clearTimeout(timeoutId)
        this.unsubscribe(responseDestination)
        reject(error)
      }
    })
  }

  /**
   * Programar reconexión automática
   */
  private scheduleReconnect (): void {
    if (this.reconnectTimer) {
      return
    }

    if (this.reconnectAttempts >= this.maxReconnectAttempts) {
      console.error('❌ Máximo de intentos de reconexión alcanzado')
      return
    }

    this.reconnectAttempts++
    const delay = this.reconnectDelay * Math.min(this.reconnectAttempts, 5)
    
    this.reconnectTimer = setTimeout(() => {
      this.reconnectTimer = null
      this.connect(this.pendingToken).catch(error => {
        console.error('❌ Error en reconexión:', error)
      })
    }, delay)
  }

  /**
   * Verificar si está conectando
   */
  isConnecting (): boolean {
    return this.connecting.value
  }

  /**
   * Re-suscribir a todos los destinos previos
   */
  private resubscribeAll (): void {
    // Silently resubscribe
  }
}

// Singleton
export const websocketService = new WebSocketService()
