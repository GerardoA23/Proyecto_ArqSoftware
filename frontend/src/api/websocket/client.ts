/**
 * Cliente WebSocket
 */

import { env } from '@/config/env'
import {
  MessageType,
  WebSocketStatus as Status,
  type WebSocketConfig,
  type WebSocketEvents,
  type WebSocketMessage,
  type WebSocketStatus,
} from '@/types/websocket.types'

export class WebSocketClient {
  private ws: WebSocket | null = null
  private config: Required<WebSocketConfig>
  private events: WebSocketEvents = {}
  private status: WebSocketStatus = Status.DISCONNECTED
  private reconnectAttempts = 0
  private reconnectTimer: ReturnType<typeof setTimeout> | null = null
  private heartbeatTimer: ReturnType<typeof setInterval> | null = null
  private messageQueue: WebSocketMessage[] = []
  private token: string | null = null

  constructor (config?: Partial<WebSocketConfig>, events?: WebSocketEvents) {
    this.config = {
      url: config?.url || env.wsUrl,
      reconnect: config?.reconnect ?? true,
      reconnectInterval: config?.reconnectInterval || 3000,
      reconnectMaxAttempts: config?.reconnectMaxAttempts || 10,
      heartbeatInterval: config?.heartbeatInterval || 30_000,
      chunkSize: config?.chunkSize || 65_536, // 64KB
      maxConcurrentUploads: config?.maxConcurrentUploads || 3,
    }
    this.events = events || {}
  }

  /**
   * Establece el token JWT para autenticación
   */
  setToken (token: string | null) {
    this.token = token
  }

  /**
   * Conecta al servidor WebSocket
   */
  connect (): Promise<void> {
    return new Promise((resolve, reject) => {
      if (this.ws && this.status === Status.CONNECTED) {
        resolve()
        return
      }

      this.status = Status.CONNECTING
      this.ws = new WebSocket(this.config.url)

      // Configurar event listeners
      this.ws.addEventListener('open', () => {
        this.handleOpen()
        resolve()
      })

      this.ws.addEventListener('close', event => {
        this.handleClose(event)
      })

      this.ws.addEventListener('error', error => {
        this.handleError(error)
        reject(error)
      })

      this.ws.addEventListener('message', event => {
        this.handleMessage(event)
      })
    })
  }

  /**
   * Desconecta del servidor WebSocket
   */
  disconnect () {
    this.status = Status.DISCONNECTING
    this.clearTimers()

    if (this.ws) {
      this.ws.close(1000, 'Client disconnect')
      this.ws = null
    }

    this.status = Status.DISCONNECTED
  }

  /**
   * Envía un mensaje al servidor
   */
  send<T = any> (type: MessageType, data: T, requestId?: string): boolean {
    const message: WebSocketMessage<T> = {
      type,
      data,
      timestamp: Date.now(),
      requestId,
    }

    if (!this.isConnected()) {
      this.messageQueue.push(message)
      return false
    }

    try {
      this.ws!.send(JSON.stringify(message))
      return true
    } catch (error) {
      return false
    }
  }

  /**
   * Envía datos binarios
   */
  sendBinary (data: ArrayBuffer): boolean {
    if (!this.isConnected()) {
      return false
    }

    try {
      this.ws!.send(data)
      return true
    } catch (error) {
      return false
    }
  }

  /**
   * Verifica si está conectado
   */
  isConnected (): boolean {
    return this.ws !== null && this.ws.readyState === WebSocket.OPEN
  }

  /**
   * Obtiene el estado actual
   */
  getStatus (): WebSocketStatus {
    return this.status
  }

  /**
   * Registra un event listener
   */
  on (event: keyof WebSocketEvents, handler: any) {
    this.events[event] = handler
  }

  /**
   * Maneja la apertura de conexión
   */
  private handleOpen () {
    this.status = Status.CONNECTED
    this.reconnectAttempts = 0

    // Autenticar si hay token
    if (this.token) {
      this.authenticate(this.token)
    }

    // Iniciar heartbeat
    this.startHeartbeat()

    // Procesar cola de mensajes
    this.processMessageQueue()

    // Notificar evento
    if (this.reconnectAttempts > 0 && this.events.onReconnected) {
      this.events.onReconnected()
    }

    if (this.events.onOpen) {
      this.events.onOpen()
    }
  }

  /**
   * Maneja el cierre de conexión
   */
  private handleClose (event: CloseEvent) {
    this.status = Status.DISCONNECTED
    this.clearTimers()

    if (this.events.onClose) {
      this.events.onClose(event)
    }

    // Intentar reconectar si no fue cierre normal
    if (
      event.code !== 1000
      && this.config.reconnect
      && this.reconnectAttempts < this.config.reconnectMaxAttempts
    ) {
      this.scheduleReconnect()
    }
  }

  /**
   * Maneja errores de conexión
   */
  private handleError (error: Event) {
    this.status = Status.ERROR

    if (this.events.onError) {
      this.events.onError(error)
    }
  }

  /**
   * Maneja mensajes recibidos
   */
  private handleMessage (event: MessageEvent) {
    try {
      const message: WebSocketMessage = JSON.parse(event.data)

      // Manejar mensajes de control
      if (message.type === MessageType.PING) {
        this.send(MessageType.PONG, {})
        return
      }

      if (message.type === MessageType.AUTH_SUCCESS) {
        return
      }

      if (message.type === MessageType.AUTH_ERROR) {
        this.disconnect()
        return
      }

      // Notificar mensaje
      if (this.events.onMessage) {
        this.events.onMessage(message)
      }
    } catch (error) {
      // Silently fail
    }
  }

  /**
   * Autentica con el servidor usando JWT
   */
  private authenticate (token: string) {
    this.send(MessageType.AUTH, { token })
  }

  /**
   * Inicia el heartbeat (ping/pong)
   */
  private startHeartbeat () {
    this.heartbeatTimer = setInterval(() => {
      if (this.isConnected()) {
        this.send(MessageType.PING, {})
      }
    }, this.config.heartbeatInterval)
  }

  /**
   * Programa la reconexión
   */
  private scheduleReconnect () {
    if (this.reconnectTimer) {
      return
    }

    this.reconnectAttempts++
    this.status = Status.RECONNECTING

    if (this.events.onReconnecting) {
      this.events.onReconnecting(this.reconnectAttempts)
    }

    this.reconnectTimer = setTimeout(() => {
      this.reconnectTimer = null
      this.connect().catch(error => {
        // Silently retry
      })
    }, this.config.reconnectInterval)
  }

  /**
   * Procesa la cola de mensajes pendientes
   */
  private processMessageQueue () {
    while (this.messageQueue.length > 0 && this.isConnected()) {
      const message = this.messageQueue.shift()
      if (message) {
        this.ws!.send(JSON.stringify(message))
      }
    }
  }

  /**
   * Limpia los timers
   */
  private clearTimers () {
    if (this.reconnectTimer) {
      clearTimeout(this.reconnectTimer)
      this.reconnectTimer = null
    }

    if (this.heartbeatTimer) {
      clearInterval(this.heartbeatTimer)
      this.heartbeatTimer = null
    }
  }
}

// Instancia singleton del cliente WebSocket
export const wsClient = new WebSocketClient()
