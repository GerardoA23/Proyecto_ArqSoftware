package com.espearqsoftware.coreapi.application.service;

import com.espearqsoftware.coreapi.application.dto.UserRequestDTO;
import com.espearqsoftware.coreapi.application.dto.UserResponseDTO;
import com.espearqsoftware.coreapi.domain.entity.Role;
import com.espearqsoftware.coreapi.domain.entity.User;
import com.espearqsoftware.coreapi.domain.repository.RoleRepository;
import com.espearqsoftware.coreapi.domain.repository.UserRepository;
import com.espearqsoftware.coreapi.infrastructure.security.KeycloakUserService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.UUID;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
@Slf4j
@Transactional(readOnly = true)
public class UserService {

    private final UserRepository userRepository;
    private final RoleRepository roleRepository;
    private final KeycloakUserService keycloakUserService;

    @Transactional
    @CacheEvict(value = "users", allEntries = true)
    public UserResponseDTO createUser(UserRequestDTO request) {
        log.info("Creating user with username: {}", request.getUsername());
        
        if (userRepository.existsByUsername(request.getUsername())) {
            throw new RuntimeException("Username already exists");
        }
        
        if (userRepository.existsByEmail(request.getEmail())) {
            throw new RuntimeException("Email already exists");
        }

        try {
            // 1. Create user in Keycloak first
            String keycloakId = keycloakUserService.createKeycloakUser(
                    request.getUsername(),
                    request.getEmail(),
                    request.getPassword(),
                    request.getFirstName(),
                    request.getLastName()
            );

            log.info("User created in Keycloak with ID: {}", keycloakId);

            // 2. Assign default USER role in Keycloak
            try {
                keycloakUserService.assignRolesToUser(keycloakId, List.of("USER"));
                log.info("Default USER role assigned to user in Keycloak: {}", keycloakId);
            } catch (Exception e) {
                log.warn("Could not assign default role in Keycloak: {}", e.getMessage());
            }

            // 3. Create user in PostgreSQL with Keycloak reference
            User user = User.builder()
                    .username(request.getUsername())
                    .email(request.getEmail())
                    .firstName(request.getFirstName())
                    .lastName(request.getLastName())
                    .keycloakId(keycloakId)
                    .active(true)
                    .build();

            // 4. Assign default USER role in PostgreSQL
            Role userRole = roleRepository.findByName("USER")
                    .orElseThrow(() -> new RuntimeException("Role USER not found in database"));
            user.getRoles().add(userRole);

            User savedUser = userRepository.save(user);
            log.info("User created successfully in PostgreSQL with ID: {} and Keycloak ID: {}", 
                     savedUser.getId(), keycloakId);
            log.info("Default USER role assigned in PostgreSQL to user: {}", savedUser.getId());
            
            return mapToDTO(savedUser);

        } catch (Exception e) {
            log.error("Error creating user: {}", e.getMessage(), e);
            throw new RuntimeException("Failed to create user: " + e.getMessage());
        }
    }

    /**
     * Find user by Keycloak ID
     * 
     * @param keycloakId Keycloak user ID
     * @return UserResponseDTO
     */
    public UserResponseDTO getUserByKeycloakId(String keycloakId) {
        log.info("Fetching user by Keycloak ID: {}", keycloakId);
        User user = userRepository.findByKeycloakId(keycloakId)
                .orElseThrow(() -> new RuntimeException("User not found with Keycloak ID: " + keycloakId));
        return mapToDTO(user);
    }

    /**
     * Assign roles to user (both in Keycloak and metadata)
     * 
     * @param userId User ID
     * @param roles List of role names
     */
    @Transactional
    public void assignRolesToUser(UUID userId, List<String> roles) {
        log.info("Assigning roles to user {}: {}", userId, roles);
        
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new RuntimeException("User not found with ID: " + userId));

        if (user.getKeycloakId() == null) {
            throw new RuntimeException("User has no Keycloak ID");
        }

        try {
            keycloakUserService.assignRolesToUser(user.getKeycloakId(), roles);
            log.info("Roles assigned successfully to user: {}", userId);
        } catch (Exception e) {
            log.error("Error assigning roles: {}", e.getMessage(), e);
            throw new RuntimeException("Failed to assign roles: " + e.getMessage());
        }
    }

    /**
     * Get user roles from Keycloak
     * 
     * @param userId User ID
     * @return List of role names
     */
    public List<String> getUserRoles(UUID userId) {
        log.info("Fetching roles for user: {}", userId);
        
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new RuntimeException("User not found with ID: " + userId));

        if (user.getKeycloakId() == null) {
            throw new RuntimeException("User has no Keycloak ID");
        }

        try {
            return keycloakUserService.getUserRoles(user.getKeycloakId());
        } catch (Exception e) {
            log.error("Error fetching user roles: {}", e.getMessage(), e);
            throw new RuntimeException("Failed to fetch user roles: " + e.getMessage());
        }
    }

    @Cacheable(value = "users", key = "#id")
    public UserResponseDTO getUserById(@lombok.NonNull UUID id) {
        log.info("Fetching user by ID: {}", id);
        User user = userRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("User not found with ID: " + id));
        return mapToDTO(user);
    }

    @Cacheable(value = "users", key = "#username")
    public UserResponseDTO getUserByUsername(String username) {
        log.info("Fetching user by username: {}", username);
        User user = userRepository.findByUsername(username)
                .orElseThrow(() -> new RuntimeException("User not found with username: " + username));
        return mapToDTO(user);
    }

    @Cacheable(value = "users")
    public List<UserResponseDTO> getAllUsers() {
        log.info("Fetching all users");
        return userRepository.findAll().stream()
                .map(this::mapToDTO)
                .collect(Collectors.toList());
    }

    @Transactional
    @CacheEvict(value = "users", allEntries = true)
    public UserResponseDTO updateUser(@lombok.NonNull UUID id, UserRequestDTO request) {
        log.info("Updating user with ID: {}", id);
        
        User user = userRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("User not found with ID: " + id));

        try {
            // 1. Update in Keycloak first
            if (user.getKeycloakId() != null) {
                keycloakUserService.updateKeycloakUser(
                        user.getKeycloakId(),
                        request.getEmail(),
                        request.getFirstName(),
                        request.getLastName()
                );
                log.info("User updated in Keycloak: {}", user.getKeycloakId());
            }

            // 2. Update in PostgreSQL
            user.setEmail(request.getEmail());
            user.setFirstName(request.getFirstName());
            user.setLastName(request.getLastName());

            user = userRepository.save(user);
            log.info("User updated successfully with ID: {}", user.getId());
            
            return mapToDTO(user);

        } catch (Exception e) {
            log.error("Error updating user: {}", e.getMessage(), e);
            throw new RuntimeException("Failed to update user: " + e.getMessage());
        }
    }

    @Transactional
    @CacheEvict(value = "users", allEntries = true)
    public void deleteUser(@lombok.NonNull UUID id) {
        log.info("Deleting user with ID: {}", id);
        
        User user = userRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("User not found with ID: " + id));

        try {
            // 1. Delete from Keycloak first
            if (user.getKeycloakId() != null) {
                keycloakUserService.deleteKeycloakUser(user.getKeycloakId());
                log.info("User deleted from Keycloak: {}", user.getKeycloakId());
            }

            // 2. Delete from PostgreSQL
            userRepository.deleteById(id);
            log.info("User deleted successfully with ID: {}", id);

        } catch (Exception e) {
            log.error("Error deleting user: {}", e.getMessage(), e);
            throw new RuntimeException("Failed to delete user: " + e.getMessage());
        }
    }

    private UserResponseDTO mapToDTO(User user) {
        return UserResponseDTO.builder()
                .id(user.getId())
                .username(user.getUsername())
                .email(user.getEmail())
                .firstName(user.getFirstName())
                .lastName(user.getLastName())
                .active(user.getActive())
                .createdAt(user.getCreatedAt())
                .updatedAt(user.getUpdatedAt())
                .build();
    }
}
