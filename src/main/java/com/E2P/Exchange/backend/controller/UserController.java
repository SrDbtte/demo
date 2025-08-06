package com.E2P.Exchange.backend.controller;

import com.E2P.Exchange.backend.exception.UserNotFoundException; // Importar la excepción personalizada
import com.E2P.Exchange.backend.model.User;
import com.E2P.Exchange.backend.model.UserStatus;
import com.E2P.Exchange.backend.service.UserService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j; // Para logging
import org.springframework.data.domain.Page; // Para el nuevo endpoint
import org.springframework.data.domain.PageRequest; // Para el nuevo endpoint
import org.springframework.data.domain.Pageable; // Para el nuevo endpoint
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.AccessDeniedException; // Importar AccessDeniedException
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.web.bind.annotation.*;

import jakarta.validation.constraints.NotNull; // Para validar RequestParam

@RestController
@RequestMapping("/api/v1/users")
@RequiredArgsConstructor
@Slf4j // Habilita el logger
public class UserController {

    private final UserService userService;

    @GetMapping("/me")
    @PreAuthorize("hasAnyRole('USER', 'ADMIN')")
    public ResponseEntity<User> getAuthenticatedUser(@AuthenticationPrincipal UserDetails userDetails) {
        log.info("Received request for authenticated user details: {}", userDetails.getUsername());
        // userDetails.getUsername() nos da el email del usuario autenticado
        return userService.findUserByEmail(userDetails.getUsername())
                .map(ResponseEntity::ok)
                .orElseThrow(() -> {
                    log.error("Authenticated user {} not found in database.", userDetails.getUsername());
                    return new UserNotFoundException("Usuario autenticado no encontrado en el sistema.");
                });
    }

    @GetMapping("/{id}")
    @PreAuthorize("hasAnyRole('USER', 'ADMIN')") // Permite a USER y ADMIN acceder
    public ResponseEntity<User> getUserById(@PathVariable Long id, @AuthenticationPrincipal UserDetails userDetails) {
        log.info("Received request to get user by ID: {} from user: {}", id, userDetails.getUsername());

        // Obtener el ID del usuario autenticado desde el servicio
        Long authenticatedUserId = userService.findUserByEmail(userDetails.getUsername())
                .orElseThrow(() -> {
                    log.error("Authenticated user {} not found in database when trying to access user ID {}.", userDetails.getUsername(), id);
                    return new UserNotFoundException("Usuario autenticado no encontrado.");
                }).getId();

        // Verificar si el usuario autenticado es ADMIN
        boolean isAdmin = userDetails.getAuthorities().stream().anyMatch(a -> a.getAuthority().equals("ROLE_ADMIN"));

        // Si no es ADMIN y el ID solicitado no es el suyo propio, denegar acceso
        if (!isAdmin && !id.equals(authenticatedUserId)) {
            log.warn("User {} (ID: {}) attempted to access user profile with ID: {} without authorization.", userDetails.getUsername(), authenticatedUserId, id);
            throw new AccessDeniedException("No tiene permisos para acceder a este perfil de usuario.");
        }

        // Buscar el usuario por ID y devolverlo, o lanzar UserNotFoundException
        return userService.findUserById(id)
                .map(ResponseEntity::ok)
                .orElseThrow(() -> {
                    log.warn("User with ID {} not found.", id);
                    return new UserNotFoundException("Usuario con ID " + id + " no encontrado.");
                });
    }

    @PutMapping("/{id}/status")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<User> updateUserStatus(@PathVariable Long id, @RequestParam @NotNull(message = "User status cannot be null") UserStatus status) {
        log.info("Admin received request to update status of user ID: {} to: {}", id, status);
        // El servicio debe lanzar excepciones (ej. UserNotFoundException, InvalidUserStatusException)
        User updatedUser = userService.updateUserStatus(id, status);
        log.info("User ID: {} status updated to: {}.", id, updatedUser.getStatus());
        return ResponseEntity.ok(updatedUser);
    }

    @PutMapping("/{id}/kyc")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<User> updateKycStatus(@PathVariable Long id, @RequestParam boolean verified) {
        log.info("Admin received request to update KYC status of user ID: {} to verified: {}", id, verified);
        // El servicio debe lanzar excepciones (ej. UserNotFoundException)
        User updatedUser = userService.setKycVerified(id, verified);
        log.info("User ID: {} KYC status updated to verified: {}.", id, updatedUser.isKycVerified());
        return ResponseEntity.ok(updatedUser);
    }

    // Nuevo endpoint: Obtener lista de usuarios (solo para admins)
    @GetMapping
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<Page<User>> getAllUsers(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size,
            @RequestParam(required = false) String emailFilter,
            @RequestParam(required = false) UserStatus statusFilter) {
        log.info("Admin received request to get all users (Page: {}, Size: {}, Email Filter: {}, Status Filter: {})", page, size, emailFilter, statusFilter);
        Pageable pageable = PageRequest.of(page, size);
        // Asume que userService.findAllUsers puede aceptar filtros opcionales
        Page<User> users = userService.findAllUsers(pageable, emailFilter, statusFilter);
        log.info("Found {} users on page {} of {} for admin.", users.getNumberOfElements(), users.getNumber() + 1, users.getTotalPages());
        return ResponseEntity.ok(users);
    }
}
