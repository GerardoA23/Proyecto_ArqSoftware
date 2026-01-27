package com.espearqsoftware.coreapi.infrastructure.security;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.keycloak.admin.client.Keycloak;
import org.keycloak.admin.client.resource.RealmResource;
import org.keycloak.admin.client.resource.UsersResource;
import org.keycloak.representations.idm.CredentialRepresentation;
import org.keycloak.representations.idm.UserRepresentation;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import jakarta.ws.rs.core.Response;
import java.util.List;

@Service
@RequiredArgsConstructor
@Slf4j
public class KeycloakUserService {

    private final Keycloak keycloak;

    @Value("${keycloak.realm}")
    private String realmName;

    public String createKeycloakUser(String username, String email, String password, 
                                     String firstName, String lastName) {
        try {
            RealmResource realmResource = keycloak.realm(realmName);
            UsersResource usersResource = realmResource.users();

            List<UserRepresentation> existingUsers = usersResource.search(username, true);
            if (!existingUsers.isEmpty()) {
                log.warn("User already exists in Keycloak: {}", username);
                return existingUsers.get(0).getId();
            }

            UserRepresentation user = new UserRepresentation();
            user.setUsername(username);
            user.setEmail(email);
            user.setFirstName(firstName);
            user.setLastName(lastName);
            user.setEnabled(true);
            user.setEmailVerified(true);

            Response response = usersResource.create(user);
            
            if (response.getStatus() == 201) {
                String userId = extractUserIdFromLocation(response.getLocation().getPath());

                setUserPassword(usersResource, userId, password);

                return userId;
            } else {
                throw new RuntimeException("Falla al crear usuario en Keycloak: HTTP " + response.getStatus());
            }

        } catch (Exception e) {
            log.error("Error creando usuario en Keycloak: {}", e.getMessage(), e);
            throw new RuntimeException("Error creando usuario en Keycloak: " + e.getMessage());
        }
    }

    public void updateKeycloakUser(String keycloakId, String email, String firstName, String lastName) {
        try {
            RealmResource realmResource = keycloak.realm(realmName);
            UsersResource usersResource = realmResource.users();

            UserRepresentation user = usersResource.get(keycloakId).toRepresentation();
            user.setEmail(email);
            user.setFirstName(firstName);
            user.setLastName(lastName);

            usersResource.get(keycloakId).update(user);

        } catch (Exception e) {
            log.error("Error actualizando usuario en Keycloak: {}", e.getMessage(), e);
            throw new RuntimeException("Error actualizando usuario en Keycloak: " + e.getMessage());
        }
    }

    public void deleteKeycloakUser(String keycloakId) {
        try {
            RealmResource realmResource = keycloak.realm(realmName);
            UsersResource usersResource = realmResource.users();

            usersResource.get(keycloakId).remove();
            log.info("Usuario eliminado de Keycloak: {}", keycloakId);

        } catch (Exception e) {
            log.error("Error eliminando usuario de Keycloak: {}", e.getMessage(), e);
            throw new RuntimeException("Error eliminando usuario de Keycloak: " + e.getMessage());
        }
    }

    public void setUserEnabled(String keycloakId, boolean enabled) {
        try {
            RealmResource realmResource = keycloak.realm(realmName);
            UsersResource usersResource = realmResource.users();

            UserRepresentation user = usersResource.get(keycloakId).toRepresentation();
            user.setEnabled(enabled);

            usersResource.get(keycloakId).update(user);
            log.info("Usuario {} en Keycloak: {}", enabled ? "habilitado" : "deshabilitado", keycloakId);

        } catch (Exception e) {
            log.error("Error actualizando estado del usuario en Keycloak: {}", e.getMessage(), e);
            throw new RuntimeException("Error actualizando estado del usuario en Keycloak: " + e.getMessage());
        }
    }

    /**
     * Asignar roles a un usuario
     */
    public void assignRolesToUser(String keycloakId, List<String> roleNames) {
        try {
            RealmResource realmResource = keycloak.realm(realmName);
            UsersResource usersResource = realmResource.users();

            var rolesResource = realmResource.roles();
            var rolesToAssign = roleNames.stream()
                    .map(roleName -> {
                        try {
                            return rolesResource.get(roleName).toRepresentation();
                        } catch (Exception e) {
                            log.warn("Rol no encontrado: {}", roleName);
                            return null;
                        }
                    })
                    .filter(java.util.Objects::nonNull)
                    .toList();

            if (rolesToAssign.isEmpty()) {
                log.warn("Roles válidos no encontrados para asignar");
                return;
            }

            // Assign roles to user
            usersResource.get(keycloakId).roles().realmLevel().add(rolesToAssign);
            log.info("Roles asignados al usuario {}: {}", keycloakId, roleNames);

        } catch (Exception e) {
            log.error("Error asignando roles al usuario: {}", e.getMessage(), e);
            throw new RuntimeException("Error asignando roles: " + e.getMessage());
        }
    }

    /**
     * Eliminar roles de un usuario
     */
    public void removeRolesFromUser(String keycloakId, List<String> roleNames) {
        try {
            RealmResource realmResource = keycloak.realm(realmName);
            UsersResource usersResource = realmResource.users();

            var rolesResource = realmResource.roles();
            var rolesToRemove = roleNames.stream()
                    .map(roleName -> {
                        try {
                            return rolesResource.get(roleName).toRepresentation();
                        } catch (Exception e) {
                            log.warn("Rol no encontrado: {}", roleName);
                            return null;
                        }
                    })
                    .filter(java.util.Objects::nonNull)
                    .toList();

            if (rolesToRemove.isEmpty()) {
                log.warn("No se encontraron roles válidos para eliminar");
                return;
            }

            usersResource.get(keycloakId).roles().realmLevel().remove(rolesToRemove);
            log.info("Roles eliminados del usuario {}: {}", keycloakId, roleNames);

        } catch (Exception e) {
            log.error("Error eliminando roles del usuario: {}", e.getMessage(), e);
            throw new RuntimeException("Error eliminando roles: " + e.getMessage());
        }
    }

    /**
     * Obtener todos los roles asignados a un usuario
     */
    public List<String> getUserRoles(String keycloakId) {
        try {
            RealmResource realmResource = keycloak.realm(realmName);
            UsersResource usersResource = realmResource.users();

            var roles = usersResource.get(keycloakId).roles().realmLevel().listAll();
            
            return roles.stream()
                    .map(org.keycloak.representations.idm.RoleRepresentation::getName)
                    .toList();

        } catch (Exception e) {
            log.error("Error obteniendo roles del usuario: {}", e.getMessage(), e);
            throw new RuntimeException("Error obteniendo roles del usuario: " + e.getMessage());
        }
    }

    /**
     * Obtener todos los roles disponibles en el realm
     */
    public List<String> getAllAvailableRoles() {
        try {
            RealmResource realmResource = keycloak.realm(realmName);
            var roles = realmResource.roles().list();
            
            return roles.stream()
                    .map(org.keycloak.representations.idm.RoleRepresentation::getName)
                    .toList();

        } catch (Exception e) {
            log.error("Error obteniendo roles disponibles: {}", e.getMessage(), e);
            throw new RuntimeException("Error obteniendo roles disponibles: " + e.getMessage());
        }
    }

    /**
     * Obtener usuario por ID de Keycloak
     */
    public UserRepresentation getUserById(String keycloakId) {
        try {
            RealmResource realmResource = keycloak.realm(realmName);
            UsersResource usersResource = realmResource.users();

            return usersResource.get(keycloakId).toRepresentation();

        } catch (Exception e) {
            log.error("Error obteniendo usuario por ID: {}", e.getMessage(), e);
            throw new RuntimeException("Error obteniendo usuario: " + e.getMessage());
        }
    }

    /**
     * Buscar usuarios por nombre de usuario
     */
    public List<UserRepresentation> searchUsersByUsername(String username) {
        try {
            RealmResource realmResource = keycloak.realm(realmName);
            UsersResource usersResource = realmResource.users();

            return usersResource.search(username, null, null, null, 0, 100);

        } catch (Exception e) {
            log.error("Error buscando usuarios: {}", e.getMessage(), e);
            throw new RuntimeException("Error buscando usuarios: " + e.getMessage());
        }
    }

    private void setUserPassword(UsersResource usersResource, String userId, String password) {
        CredentialRepresentation credential = new CredentialRepresentation();
        credential.setType(CredentialRepresentation.PASSWORD);
        credential.setValue(password);
        credential.setTemporary(false);

        usersResource.get(userId).resetPassword(credential);
        log.info("Contraseña establecida para el usuario: {}", userId);
    }

    private String extractUserIdFromLocation(String locationPath) {
        String[] parts = locationPath.split("/");
        return parts[parts.length - 1];
    }
}
