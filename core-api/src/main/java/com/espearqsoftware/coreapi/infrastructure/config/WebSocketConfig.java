package com.espearqsoftware.coreapi.infrastructure.config;

import com.espearqsoftware.coreapi.infrastructure.security.JwtWebSocketInterceptor;
import lombok.RequiredArgsConstructor;
import org.springframework.context.annotation.Configuration;
import org.springframework.messaging.simp.config.ChannelRegistration;
import org.springframework.messaging.simp.config.MessageBrokerRegistry;
import org.springframework.web.socket.config.annotation.EnableWebSocketMessageBroker;
import org.springframework.web.socket.config.annotation.StompEndpointRegistry;
import org.springframework.web.socket.config.annotation.WebSocketMessageBrokerConfigurer;
import org.springframework.web.socket.config.annotation.WebSocketTransportRegistration;

@Configuration
@EnableWebSocketMessageBroker
@RequiredArgsConstructor
public class WebSocketConfig implements WebSocketMessageBrokerConfigurer {

    private final JwtWebSocketInterceptor jwtWebSocketInterceptor;

    @Override
    public void registerStompEndpoints(StompEndpointRegistry registry) {
        registry.addEndpoint("/ws/upload")
                .setAllowedOriginPatterns("*")
                .withSockJS();

        registry.addEndpoint("/ws/notifications")
                .setAllowedOriginPatterns("*")
                .withSockJS();

        registry.addEndpoint("/ws")
                .setAllowedOriginPatterns("*");
    }

    @Override
    public void configureMessageBroker(MessageBrokerRegistry registry) {
        // Habilitar un broker simple en memoria con destinos /topic y /queue
        registry.enableSimpleBroker("/topic", "/queue");
        
        // Prefijo de destino de la aplicación para mensajes del cliente
        registry.setApplicationDestinationPrefixes("/app");
        
        // Prefijo de destino de usuario para mensajes específicos de usuario
        registry.setUserDestinationPrefix("/user");
    }

    @Override
    public void configureClientInboundChannel(ChannelRegistration registration) {
        registration.interceptors(jwtWebSocketInterceptor);
    }

    @Override
    public void configureWebSocketTransport(WebSocketTransportRegistration registration) {
        // Aumentar límites para permitir archivos grandes
        registration
                .setMessageSizeLimit(50 * 1024 * 1024)
                .setSendBufferSizeLimit(50 * 1024 * 1024)
                .setSendTimeLimit(60 * 1000)
                .setTimeToFirstMessage(30 * 1000);
    }
}
