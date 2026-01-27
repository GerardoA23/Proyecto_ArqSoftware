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
        
        if (userRepository.existsByUsername(request.getUsername())) {
            throw new RuntimeException("Nombre de usuario ya existe");
        }
        
        if (userRepository.existsByEmail(request.getEmail())) {
            throw new RuntimeException("El correo electrónico ya existe");
        }

        try {
            String keycloakId = keycloakUserService.createKeycloakUser(
                    request.getUsername(),
                    request.getEmail(),
                    request.getPassword(),
                    request.getFirstName(),
                    request.getLastName()
            );

            try {
                keycloakUserService.assignRolesToUser(keycloakId, List.of("USER"));
            } catch (Exception e) {
                log.warn("No se pudo asignar el rol predeterminado en Keycloak: {}", e.getMessage());
            }

            User user = User.builder()
                    .username(request.getUsername())
                    .email(request.getEmail())
                    .firstName(request.getFirstName())
                    .lastName(request.getLastName())
                    .keycloakId(keycloakId)
                    .active(true)
                    .build();

            Role userRole = roleRepository.findByName("USER")
                    .orElseThrow(() -> new RuntimeException("Role USER not found in database"));
            user.getRoles().add(userRole);

            User savedUser = userRepository.save(user);
            
            return mapToDTO(savedUser);

        } catch (Exception e) {
            log.error("Error creando usuario: {}", e.getMessage(), e);
            throw new RuntimeException("Fallo creando usuario: " + e.getMessage());
        }
    }

    /**
     * Encontrar usuario por Keycloak ID
     */
    public UserResponseDTO getUserByKeycloakId(String keycloakId) {
        User user = userRepository.findByKeycloakId(keycloakId)
                .orElseThrow(() -> new RuntimeException("Usuario no encontrado con Keycloak ID: " + keycloakId));
        return mapToDTO(user);
    }

    /**
     * Asignar roles a usuario (tanto en Keycloak como en metadata)
     */
    @Transactional
    public void assignRolesToUser(UUID userId, List<String> roles) {
        
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new RuntimeException("Usuario no encontrado con ID: " + userId));

        if (user.getKeycloakId() == null) {
            throw new RuntimeException("Usuario no tiene ID de Keycloak");
        }

        try {
            keycloakUserService.assignRolesToUser(user.getKeycloakId(), roles);
        } catch (Exception e) {
            log.error("Error asignando roles: {}", e.getMessage(), e);
            throw new RuntimeException("Fallo asignando roles: " + e.getMessage());
        }
    }

    /**
     * Obtener roles de usuario desde Keycloak
     */
    public List<String> getUserRoles(UUID userId) {
        
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new RuntimeException("Usuario no encontrado con ID: " + userId));

        if (user.getKeycloakId() == null) {
            throw new RuntimeException("Usuario no tiene ID de Keycloak");
        }

        try {
            return keycloakUserService.getUserRoles(user.getKeycloakId());
        } catch (Exception e) {
            log.error("Error obteniendo roles de usuario: {}", e.getMessage(), e);
            throw new RuntimeException("Fallo obteniendo roles de usuario: " + e.getMessage());
        }
    }

    @Cacheable(value = "users", key = "#id")
    public UserResponseDTO getUserById(@lombok.NonNull UUID id) {
        User user = userRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("Usuario no encontrado con ID: " + id));
        return mapToDTO(user);
    }

    @Cacheable(value = "users", key = "#username")
    public UserResponseDTO getUserByUsername(String username) {
        User user = userRepository.findByUsername(username)
                .orElseThrow(() -> new RuntimeException("Usuario no encontrado con username: " + username));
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
        
        User user = userRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("Usuario no encontrado con ID: " + id));

        try {
            if (user.getKeycloakId() != null) {
                keycloakUserService.updateKeycloakUser(
                        user.getKeycloakId(),
                        request.getEmail(),
                        request.getFirstName(),
                        request.getLastName()
                );
            }

            user.setEmail(request.getEmail());
            user.setFirstName(request.getFirstName());
            user.setLastName(request.getLastName());

            user = userRepository.save(user);
            
            return mapToDTO(user);

        } catch (Exception e) {
            log.error("Error actualizando usuario: {}", e.getMessage(), e);
            throw new RuntimeException("Fallo actualizando usuario: " + e.getMessage());
        }
    }

    @Transactional
    @CacheEvict(value = "users", allEntries = true)
    public void deleteUser(@lombok.NonNull UUID id) {
        log.info("Eliminando usuario con ID: {}", id);
        
        User user = userRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("Usuario no encontrado con ID: " + id));

        try {
            if (user.getKeycloakId() != null) {
                keycloakUserService.deleteKeycloakUser(user.getKeycloakId());
                log.info("Usuario eliminado de Keycloak: {}", user.getKeycloakId());
            }

            userRepository.deleteById(id);
            log.info("Usuario eliminado exitosamente con ID: {}", id);

        } catch (Exception e) {
            log.error("Error eliminando usuario: {}", e.getMessage(), e);
            throw new RuntimeException("Fallo eliminando usuario: " + e.getMessage());
        }
    }

    private UserResponseDTO mapToDTO(User user) {
        return UserResponseDTO.builder()
                .id(user.getId())
                .keycloakId(user.getKeycloakId())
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
