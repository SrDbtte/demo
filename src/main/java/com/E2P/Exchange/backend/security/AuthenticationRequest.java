package com.E2P.Exchange.backend.security;

import jakarta.validation.constraints.Email; // Importar para @Email
import jakarta.validation.constraints.NotBlank; // Importar para @NotBlank
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;


@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
public class AuthenticationRequest {

    @NotBlank(message = "El email no puede estar vacío")
    @Email(message = "El email debe tener un formato válido")
    private String email;

    @NotBlank(message = "La contraseña no puede estar vacía")
    private String password; // Cambiado a 'private'
}