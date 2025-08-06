package com.E2P.Exchange.backend.security;

import com.E2P.Exchange.backend.model.UserStatus; // Importar tu enum UserStatus
import com.E2P.Exchange.backend.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.AuthenticationProvider;
import org.springframework.security.authentication.dao.DaoAuthenticationProvider;
import org.springframework.security.config.annotation.authentication.configuration.AuthenticationConfiguration;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;

@Configuration
@RequiredArgsConstructor
public class ApplicationConfig {

    private final UserRepository userRepository;

    @Bean
    public UserDetailsService userDetailsService() {
        return username -> userRepository.findByEmail(username)
                .map(user -> org.springframework.security.core.userdetails.User.builder()
                        .username(user.getEmail())
                        .password(user.getPasswordHash())
                        .roles(user.getRoles().stream()
                                .map(role -> role.getName().replace("ROLE_", "")) // Eliminar "ROLE_" para roles en Spring Security
                                .toArray(String[]::new))
                        // Vincula los estados de Spring Security con tu UserStatus
                        .accountExpired(false) // Si no tienes lógica de expiración de cuenta, déjalo en false
                        .accountLocked(user.getStatus() == UserStatus.BLOCKED) // Bloqueado si el estado es BLOCKED
                        .credentialsExpired(false) // Si no tienes lógica de expiración de credenciales, déjalo en false
                        .disabled(user.getStatus() == UserStatus.SUSPENDED || user.getStatus() == UserStatus.PENDING_VERIFICATION) // Deshabilitado si está SUSPENDED o PENDING_VERIFICATION
                        .build())
                .orElseThrow(() -> new UsernameNotFoundException("Usuario no encontrado"));
    }

    @Bean
    public AuthenticationProvider authenticationProvider() {
        DaoAuthenticationProvider authProvider = new DaoAuthenticationProvider();
        authProvider.setUserDetailsService(userDetailsService());
        authProvider.setPasswordEncoder(passwordEncoder());
        return authProvider;
    }

    @Bean
    public AuthenticationManager authenticationManager(AuthenticationConfiguration config) throws Exception {
        return config.getAuthenticationManager();
    }

    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }
}