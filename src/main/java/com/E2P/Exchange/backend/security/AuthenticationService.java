package com.E2P.Exchange.backend.security;

import com.E2P.Exchange.backend.exception.UserAlreadyExistsException; // Asegúrate de crear esta
import com.E2P.Exchange.backend.exception.UserNotFoundException; // Asegúrate de crear esta
import com.E2P.Exchange.backend.model.User;
import com.E2P.Exchange.backend.service.UserService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j; // Para logging
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.BadCredentialsException; // Importar esta excepción
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.userdetails.UserDetails; // Importar UserDetails
import org.springframework.security.core.userdetails.UserDetailsService; // Importar UserDetailsService
import org.springframework.stereotype.Service;
// No se necesita PasswordEncoder directamente aquí, UserService lo usa para registrar
// import org.springframework.security.crypto.password.PasswordEncoder;


@Service
@RequiredArgsConstructor
@Slf4j // Habilita el logger
public class AuthenticationService {

    private final UserService userService;
    private final JwtService jwtService;
    private final AuthenticationManager authenticationManager;
    private final UserDetailsService userDetailsService; // Inyectar UserDetailsService

    public AuthenticationResponse register(RegisterRequest request) {
        log.info("Attempting to register new user with email: {}", request.getEmail());

        // La creación de roles por defecto (ROLE_USER) debe ir en un CommandLineRunner
        // para ejecutarse una sola vez al inicio de la aplicación, no en cada registro.
        // userService.createRoleIfNotFound("ROLE_USER");

        try {
            User user = userService.registerNewUser(
                    request.getEmail(),
                    request.getPassword(), // La codificación se hace dentro de UserService
                    request.getFirstName(),
                    request.getLastName()
            );

            // Carga los UserDetails usando el UserDetailsService configurado
            UserDetails userDetails = userDetailsService.loadUserByUsername(user.getEmail());
            var jwtToken = jwtService.generateToken(userDetails);

            log.info("User registered successfully: {}", user.getEmail());
            return AuthenticationResponse.builder()
                    .token(jwtToken)
                    .message("Registro exitoso. Verificación de email/KYC pendiente.")
                    .userId(user.getId()) // Añadir si AuthenticationResponse se actualiza
                    .email(user.getEmail()) // Añadir si AuthenticationResponse se actualiza
                    .firstName(user.getFirstName()) // Añadir si AuthenticationResponse se actualiza
                    .roles(user.getRoles().stream().map(r -> r.getName().replace("ROLE_", "")).toList()) // Añadir si AuthenticationResponse se actualiza
                    .kycVerified(user.isKycVerified()) // Añadir si AuthenticationResponse se actualiza
                    .status(user.getStatus().getDisplayName()) // Añadir si AuthenticationResponse se actualiza
                    .build();
        } catch (UserAlreadyExistsException e) {
            log.warn("Registration failed: User with email {} already exists.", request.getEmail());
            throw e; // Propagar la excepción para que el ControllerAdvice la maneje
        } catch (Exception e) {
            log.error("An unexpected error occurred during registration for email {}: {}", request.getEmail(), e.getMessage());
            throw new RuntimeException("Error inesperado durante el registro.", e); // Excepción genérica para errores inesperados
        }
    }


    public AuthenticationResponse authenticate(AuthenticationRequest request) {
        log.info("Attempting to authenticate user with email: {}", request.getEmail());
        try {
            authenticationManager.authenticate(
                    new UsernamePasswordAuthenticationToken(
                            request.getEmail(),
                            request.getPassword()
                    )
            );
        } catch (BadCredentialsException e) {
            log.warn("Authentication failed for user {}: Invalid credentials.", request.getEmail());
            throw new BadCredentialsException("Credenciales inválidas."); // Lanza una excepción específica para que el ControllerAdvice la capture
        } catch (Exception e) {
            log.error("An unexpected error occurred during authentication for email {}: {}", request.getEmail(), e.getMessage());
            throw new RuntimeException("Error inesperado durante la autenticación.", e);
        }

        // Si la autenticación es exitosa, carga los detalles del usuario y genera el token
        User user = userService.findUserByEmail(request.getEmail())
                .orElseThrow(() -> {
                    log.error("User {} not found after successful authentication. This indicates a data inconsistency.", request.getEmail());
                    return new UserNotFoundException("Usuario no encontrado después de autenticación exitosa."); // Esto no debería pasar, pero es un fallback seguro
                });

        UserDetails userDetails = userDetailsService.loadUserByUsername(user.getEmail());
        var jwtToken = jwtService.generateToken(userDetails);

        log.info("User authenticated successfully: {}", user.getEmail());
        return AuthenticationResponse.builder()
                .token(jwtToken)
                .message("Autenticación exitosa.")
                .userId(user.getId()) // Añadir si AuthenticationResponse se actualiza
                .email(user.getEmail()) // Añadir si AuthenticationResponse se actualiza
                .firstName(user.getFirstName()) // Añadir si AuthenticationResponse se actualiza
                .roles(user.getRoles().stream().map(r -> r.getName().replace("ROLE_", "")).toList()) // Añadir si AuthenticationResponse se actualiza
                .kycVerified(user.isKycVerified()) // Añadir si AuthenticationResponse se actualiza
                .status(user.getStatus().getDisplayName()) // Añadir si AuthenticationResponse se actualiza
                .build();
    }
}
