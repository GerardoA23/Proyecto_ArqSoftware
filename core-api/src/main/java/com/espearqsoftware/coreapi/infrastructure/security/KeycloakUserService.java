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

    // ============ Create User in Keycloak ============

    public String createKeycloakUser(String username, String email, String password, 
                                     String firstName, String lastName) {
        try {
            RealmResource realmResource = keycloak.realm(realmName);
            UsersResource usersResource = realmResource.users();

            // Check if user already exists
            List<UserRepresentation> existingUsers = usersResource.search(username, true);
            if (!existingUsers.isEmpty()) {
                log.warn("User already exists in Keycloak: {}", username);
                return existingUsers.get(0).getId();
            }

            // Create user representation
            UserRepresentation user = new UserRepresentation();
            user.setUsername(username);
            user.setEmail(email);
            user.setFirstName(firstName);
            user.setLastName(lastName);
            user.setEnabled(true);
            user.setEmailVerified(true);

            // Create user
            Response response = usersResource.create(user);
            
            if (response.getStatus() == 201) {
                String userId = extractUserIdFromLocation(response.getLocation().getPath());
                log.info("User created in Keycloak with ID: {}", userId);

                // Set password
                setUserPassword(usersResource, userId, password);

                return userId;
            } else {
                log.error("Failed to create user in Keycloak. Status: {}", response.getStatus());
                throw new RuntimeException("Failed to create user in Keycloak");
            }

        } catch (Exception e) {
            log.error("Error creating user in Keycloak: {}", e.getMessage(), e);
            throw new RuntimeException("Error creating user in Keycloak: " + e.getMessage());
        }
    }

    // ============ Update User in Keycloak ============

    public void updateKeycloakUser(String keycloakId, String email, String firstName, String lastName) {
        try {
            RealmResource realmResource = keycloak.realm(realmName);
            UsersResource usersResource = realmResource.users();

            UserRepresentation user = usersResource.get(keycloakId).toRepresentation();
            user.setEmail(email);
            user.setFirstName(firstName);
            user.setLastName(lastName);

            usersResource.get(keycloakId).update(user);
            log.info("User updated in Keycloak: {}", keycloakId);

        } catch (Exception e) {
            log.error("Error updating user in Keycloak: {}", e.getMessage(), e);
            throw new RuntimeException("Error updating user in Keycloak: " + e.getMessage());
        }
    }

    // ============ Delete User from Keycloak ============

    public void deleteKeycloakUser(String keycloakId) {
        try {
            RealmResource realmResource = keycloak.realm(realmName);
            UsersResource usersResource = realmResource.users();

            usersResource.get(keycloakId).remove();
            log.info("User deleted from Keycloak: {}", keycloakId);

        } catch (Exception e) {
            log.error("Error deleting user from Keycloak: {}", e.getMessage(), e);
            throw new RuntimeException("Error deleting user from Keycloak: " + e.getMessage());
        }
    }

    // ============ Enable/Disable User ============

    public void setUserEnabled(String keycloakId, boolean enabled) {
        try {
            RealmResource realmResource = keycloak.realm(realmName);
            UsersResource usersResource = realmResource.users();

            UserRepresentation user = usersResource.get(keycloakId).toRepresentation();
            user.setEnabled(enabled);

            usersResource.get(keycloakId).update(user);
            log.info("User {} in Keycloak: {}", enabled ? "enabled" : "disabled", keycloakId);

        } catch (Exception e) {
            log.error("Error updating user status in Keycloak: {}", e.getMessage(), e);
            throw new RuntimeException("Error updating user status in Keycloak: " + e.getMessage());
        }
    }

    // ============ Role Management ============

    /**
     * Assign roles to a user
     * 
     * @param keycloakId Keycloak user ID
     * @param roleNames List of role names to assign
     */
    public void assignRolesToUser(String keycloakId, List<String> roleNames) {
        try {
            RealmResource realmResource = keycloak.realm(realmName);
            UsersResource usersResource = realmResource.users();

            // Get available realm roles
            var rolesResource = realmResource.roles();
            var rolesToAssign = roleNames.stream()
                    .map(roleName -> {
                        try {
                            return rolesResource.get(roleName).toRepresentation();
                        } catch (Exception e) {
                            log.warn("Role not found: {}", roleName);
                            return null;
                        }
                    })
                    .filter(java.util.Objects::nonNull)
                    .toList();

            if (rolesToAssign.isEmpty()) {
                log.warn("No valid roles found to assign");
                return;
            }

            // Assign roles to user
            usersResource.get(keycloakId).roles().realmLevel().add(rolesToAssign);
            log.info("Roles assigned to user {}: {}", keycloakId, roleNames);

        } catch (Exception e) {
            log.error("Error assigning roles to user: {}", e.getMessage(), e);
            throw new RuntimeException("Error assigning roles: " + e.getMessage());
        }
    }

    /**
     * Remove roles from a user
     * 
     * @param keycloakId Keycloak user ID
     * @param roleNames List of role names to remove
     */
    public void removeRolesFromUser(String keycloakId, List<String> roleNames) {
        try {
            RealmResource realmResource = keycloak.realm(realmName);
            UsersResource usersResource = realmResource.users();

            // Get available realm roles
            var rolesResource = realmResource.roles();
            var rolesToRemove = roleNames.stream()
                    .map(roleName -> {
                        try {
                            return rolesResource.get(roleName).toRepresentation();
                        } catch (Exception e) {
                            log.warn("Role not found: {}", roleName);
                            return null;
                        }
                    })
                    .filter(java.util.Objects::nonNull)
                    .toList();

            if (rolesToRemove.isEmpty()) {
                log.warn("No valid roles found to remove");
                return;
            }

            // Remove roles from user
            usersResource.get(keycloakId).roles().realmLevel().remove(rolesToRemove);
            log.info("Roles removed from user {}: {}", keycloakId, roleNames);

        } catch (Exception e) {
            log.error("Error removing roles from user: {}", e.getMessage(), e);
            throw new RuntimeException("Error removing roles: " + e.getMessage());
        }
    }

    /**
     * Get all roles assigned to a user
     * 
     * @param keycloakId Keycloak user ID
     * @return List of role names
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
            log.error("Error getting user roles: {}", e.getMessage(), e);
            throw new RuntimeException("Error getting user roles: " + e.getMessage());
        }
    }

    /**
     * Get all available roles in the realm
     * 
     * @return List of role names
     */
    public List<String> getAllAvailableRoles() {
        try {
            RealmResource realmResource = keycloak.realm(realmName);
            var roles = realmResource.roles().list();
            
            return roles.stream()
                    .map(org.keycloak.representations.idm.RoleRepresentation::getName)
                    .toList();

        } catch (Exception e) {
            log.error("Error getting available roles: {}", e.getMessage(), e);
            throw new RuntimeException("Error getting available roles: " + e.getMessage());
        }
    }

    /**
     * Get user by Keycloak ID
     * 
     * @param keycloakId Keycloak user ID
     * @return UserRepresentation
     */
    public UserRepresentation getUserById(String keycloakId) {
        try {
            RealmResource realmResource = keycloak.realm(realmName);
            UsersResource usersResource = realmResource.users();

            return usersResource.get(keycloakId).toRepresentation();

        } catch (Exception e) {
            log.error("Error getting user by ID: {}", e.getMessage(), e);
            throw new RuntimeException("Error getting user: " + e.getMessage());
        }
    }

    /**
     * Search users by username
     * 
     * @param username Username to search
     * @return List of matching users
     */
    public List<UserRepresentation> searchUsersByUsername(String username) {
        try {
            RealmResource realmResource = keycloak.realm(realmName);
            UsersResource usersResource = realmResource.users();

            return usersResource.search(username, null, null, null, 0, 100);

        } catch (Exception e) {
            log.error("Error searching users: {}", e.getMessage(), e);
            throw new RuntimeException("Error searching users: " + e.getMessage());
        }
    }

    // ============ Private Methods ============

    private void setUserPassword(UsersResource usersResource, String userId, String password) {
        CredentialRepresentation credential = new CredentialRepresentation();
        credential.setType(CredentialRepresentation.PASSWORD);
        credential.setValue(password);
        credential.setTemporary(false);

        usersResource.get(userId).resetPassword(credential);
        log.info("Password set for user: {}", userId);
    }

    private String extractUserIdFromLocation(String locationPath) {
        String[] parts = locationPath.split("/");
        return parts[parts.length - 1];
    }
}
