package com.E2P.Exchange.backend.security;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List; // Para los roles

@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
public class AuthenticationResponse {
    private String token;
    private String message; // Para mensajes de éxito, por ejemplo "Autenticación exitosa"

    // Opcional: Información básica del usuario para evitar una llamada adicional
    private Long userId;
    private String email;
    private String firstName;
    private List<String> roles; // Nombres de roles, ej. ["ADMIN", "USER"]
    private boolean kycVerified;
    private String status; // El UserStatus como String
}