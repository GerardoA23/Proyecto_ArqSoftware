package com.espearqsoftware.coreapi.infrastructure.config;

import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.context.annotation.Configuration;

@Data
@Configuration
@ConfigurationProperties(prefix = "keycloak")
public class KeycloakProperties {
    
    private String realm;
    
    private Admin admin = new Admin();
    
    @Data
    public static class Admin {
        private String serverUrl;
        private String realm;
        private String clientId;
        private String clientSecret;
        private String username;
        private String password;
    }
}
