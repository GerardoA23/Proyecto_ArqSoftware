package com.espearqsoftware.coreapi.infrastructure.config;

import lombok.Data;
import org.keycloak.OAuth2Constants;
import org.keycloak.admin.client.Keycloak;
import org.keycloak.admin.client.KeycloakBuilder;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * Keycloak Admin Client Configuration
 * 
 * This configuration creates a Keycloak admin client bean that can be used
 * to interact with Keycloak Admin REST API for user management, role management, etc.
 * 
 * The admin client authenticates using service account credentials (client credentials grant)
 * or admin username/password.
 */
@Configuration
@ConfigurationProperties(prefix = "keycloak.admin")
@Data
public class KeycloakAdminConfig {

    // ============ Properties ============
    
    private String serverUrl;
    private String realm;
    private String clientId;
    private String clientSecret;
    private String username;
    private String password;

    // ============ Bean Configuration ============

    /**
     * Creates Keycloak admin client bean
     * 
     * This bean is used by KeycloakUserService to perform administrative operations
     * like creating users, assigning roles, etc.
     * 
     * @return Keycloak admin client instance
     */
    @Bean
    public Keycloak keycloakAdminClient() {
        return KeycloakBuilder.builder()
                .serverUrl(serverUrl)
                .realm(realm)
                .clientId(clientId)
                .grantType(OAuth2Constants.PASSWORD)
                .username(username)
                .password(password)
                .build();
    }
}
