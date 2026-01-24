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

    // ============ STOMP Endpoints ============

    @Override
    public void registerStompEndpoints(StompEndpointRegistry registry) {
        // SockJS endpoints (for browsers)
        registry.addEndpoint("/ws/upload")
                .setAllowedOriginPatterns("*")
                .withSockJS();

        registry.addEndpoint("/ws/notifications")
                .setAllowedOriginPatterns("*")
                .withSockJS();

        // Native WebSocket endpoints (for Postman/testing)
        registry.addEndpoint("/ws")
                .setAllowedOriginPatterns("*");
    }

    // ============ Message Broker ============

    @Override
    public void configureMessageBroker(MessageBrokerRegistry registry) {
        // Enable simple broker for topic subscriptions
        registry.enableSimpleBroker("/topic", "/queue");
        
        // Application destination prefix for client messages
        registry.setApplicationDestinationPrefixes("/app");
        
        // User destination prefix for user-specific messages
        registry.setUserDestinationPrefix("/user");
    }

    // ============ Channel Interceptor (JWT Validation) ============

    @Override
    public void configureClientInboundChannel(ChannelRegistration registration) {
        registration.interceptors(jwtWebSocketInterceptor);
    }

    // ============ WebSocket Transport Configuration ============

    @Override
    public void configureWebSocketTransport(WebSocketTransportRegistration registration) {
        // Increase message size limits for file uploads
        registration
                .setMessageSizeLimit(10 * 1024 * 1024)      // 10 MB max message size
                .setSendBufferSizeLimit(10 * 1024 * 1024)   // 10 MB send buffer
                .setSendTimeLimit(20 * 1000);                // 20 seconds timeout
    }
}
