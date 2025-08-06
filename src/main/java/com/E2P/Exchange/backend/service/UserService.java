package com.E2P.Exchange.backend.service;

import com.E2P.Exchange.backend.exception.ResourceNotFoundException; // Asume que esta excepción personalizada existe
import com.E2P.Exchange.backend.exception.UserAlreadyExistsException; // Asume que esta excepción personalizada existe

import com.E2P.Exchange.backend.model.Role;
import com.E2P.Exchange.backend.model.User;
import com.E2P.Exchange.backend.model.UserStatus;
import com.E2P.Exchange.backend.repository.RoleRepository;
import com.E2P.Exchange.backend.repository.UserRepository;
import lombok.RequiredArgsConstructor; // Usando Lombok para el constructor
import lombok.extern.slf4j.Slf4j; // Para logging

import org.springframework.data.domain.Page; // Importar Page
import org.springframework.data.domain.Pageable; // Importar Pageable
import org.springframework.data.jpa.domain.Specification; // Importar Specification para consultas dinámicas
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import jakarta.persistence.criteria.Predicate; // Importar Predicate
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;


@Service
@RequiredArgsConstructor // Lombok generará el constructor para los campos finales
@Slf4j // Lombok proporcionará el campo 'log'
public class UserService { // Esta clase actúa como la implementación del servicio

    private final UserRepository userRepository;
    private final RoleRepository roleRepository;
    private final PasswordEncoder passwordEncoder;

    @Transactional
    public User registerNewUser(String email, String password, String firstName, String lastName) {
        log.info("Intentando registrar nuevo usuario con correo electrónico: {}", email);

        if (userRepository.findByEmail(email).isPresent()) {
            log.warn("Fallo en el registro: Correo electrónico ya registrado: {}", email);
            throw new UserAlreadyExistsException("El correo electrónico ya está registrado.");
        }

        User newUser = User.builder() // Asumiendo que usas @Builder en tu entidad User
                .email(email)
                .passwordHash(passwordEncoder.encode(password)) // Hashea la contraseña
                .firstName(firstName)
                .lastName(lastName)
                .status(UserStatus.PENDING_VERIFICATION) // Estado inicial
                .kycVerified(false) // No verificado inicialmente
                .createdAt(LocalDateTime.now())
                .updatedAt(LocalDateTime.now())
                .build();

        // Asigna el rol por defecto (ej. ROLE_USER)
        Role userRole = roleRepository.findByName("ROLE_USER")
                .orElseGet(() -> {
                    log.error("Rol 'ROLE_USER' no encontrado. Creándolo ahora. Asegúrate de que los roles se siembren correctamente.");
                    // Este escenario idealmente debería manejarse con una siembra adecuada
                    return createRoleIfNotFound("ROLE_USER");
                });

        Set<Role> roles = new HashSet<>();
        roles.add(userRole);
        newUser.setRoles(roles);

        User savedUser = userRepository.save(newUser);
        log.info("Nuevo usuario registrado correctamente con ID: {} y correo electrónico: {}", savedUser.getId(), savedUser.getEmail());
        return savedUser;
    }

    public Optional<User> findUserByEmail(String email) {
        log.debug("Intentando encontrar usuario por correo electrónico: {}", email);
        return userRepository.findByEmail(email);
    }

    public Optional<User> findUserById(Long id) {
        log.debug("Intentando encontrar usuario por ID: {}", id);
        return userRepository.findById(id);
    }

    @Transactional
    public User updateUserStatus(Long userId, UserStatus newStatus) {
        log.info("Intentando actualizar el estado del usuario ID {} a {}", userId, newStatus);
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("Usuario no encontrado con ID: " + userId));

        if (user.getStatus() == newStatus) {
            log.debug("El usuario {} ya tiene el estado {}. No se necesita actualización.", userId, newStatus);
            return user; // No se necesita cambio
        }

        user.setStatus(newStatus);
        user.setUpdatedAt(LocalDateTime.now());
        User updatedUser = userRepository.save(user);
        log.info("Estado del usuario ID {} actualizado a {}", userId, newStatus);
        return updatedUser;
    }

    @Transactional
    public User setKycVerified(Long userId, boolean verified) {
        log.info("Intentando establecer la verificación KYC para el usuario ID {} en {}", userId, verified);
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("Usuario no encontrado con ID: " + userId));

        if (user.isKycVerified() == verified) {
            log.debug("La verificación KYC del usuario {} ya está en {}. No se necesita actualización.", userId, verified);
            return user; // No se necesita cambio
        }

        user.setKycVerified(verified);
        user.setUpdatedAt(LocalDateTime.now());
        User updatedUser = userRepository.save(user);
        log.info("Verificación KYC del usuario ID {} establecida en {}", userId, verified);
        return updatedUser;
    }

    /**
     * Método de utilidad para crear un rol si no existe.
     * Útil para la inicialización o siembra de la aplicación.
     * @param roleName El nombre del rol (por ejemplo, "ROLE_USER", "ROLE_ADMIN").
     * @return El rol existente o recién creado.
     */
    @Transactional
    public Role createRoleIfNotFound(String roleName) {
        log.info("Verificando rol: {}", roleName);
        return roleRepository.findByName(roleName)
                .orElseGet(() -> {
                    Role newRole = new Role();
                    newRole.setName(roleName);
                    Role savedRole = roleRepository.save(newRole);
                    log.info("Rol '{}' creado correctamente.", roleName);
                    return savedRole;
                });
    }

    /**
     * Recupera una lista paginada de todos los usuarios, con filtro opcional por término de búsqueda y estado.
     * Este método es el que faltaba y causaba el error en UserController.
     * @param pageable Información de paginación (número de página, tamaño, orden).
     * @param searchTerm Término de búsqueda opcional para filtrar usuarios (ej. nombre de usuario, email). Puede ser nulo o vacío.
     * @param status UserStatus opcional para filtrar usuarios. Puede ser nulo.
     * @return Una Página de objetos User.
     */
    @Transactional(readOnly = true) // Es una operación de solo lectura
    public Page<User> findAllUsers(Pageable pageable, String searchTerm, UserStatus status) {
        log.debug("Buscando todos los usuarios con término de búsqueda: '{}' y estado: '{}' en la página: {}", searchTerm, status, pageable.getPageNumber());

        // Construye una consulta dinámica usando Specification para filtrar
        Specification<User> spec = (root, query, cb) -> {
            List<Predicate> predicates = new ArrayList<>();

            // Añade filtro por término de búsqueda si se proporciona
            if (searchTerm != null && !searchTerm.trim().isEmpty()) {
                String likePattern = "%" + searchTerm.toLowerCase() + "%";
                predicates.add(cb.or(
                        cb.like(cb.lower(root.get("username")), likePattern), // Busca por nombre de usuario
                        cb.like(cb.lower(root.get("email")), likePattern),    // Busca por email
                        cb.like(cb.lower(root.get("firstName")), likePattern), // Busca por nombre
                        cb.like(cb.lower(root.get("lastName")), likePattern)  // Busca por apellido
                ));
            }

            // Añade filtro por estado si se proporciona
            if (status != null) {
                predicates.add(cb.equal(root.get("status"), status));
            }

            return cb.and(predicates.toArray(new Predicate[0]));
        };

        return userRepository.findAll(spec, pageable);
    }
}
