package com.E2P.Exchange.backend.security;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
@Data                // ¡Esta es la principal! Genera getters, setters, toString, equals, hashCode
@Builder             // Para poder construir objetos RegisterRequest de forma fluida: RegisterRequest.builder().username("...").password("...").build();
@NoArgsConstructor   // Genera un constructor sin argumentos (útil para la deserialización JSON)
@AllArgsConstructor  // Genera un constructor con todos los argumentos (útil para tests o inicialización directa)
public class RegisterRequest {

// Si se implementa la confirmación de contraseña, podrías necesitar una anotación personalizada
// @PasswordMatches // Ejemplo de anotación de validación personalizada a nivel de clase


    @NotBlank(message = "El nombre no puede estar vacío")
    private String firstName;

    @NotBlank(message = "El apellido no puede estar vacío")
    private String lastName;

    @NotBlank(message = "El email no puede estar vacío")
    @Email(message = "El email debe tener un formato válido")
    private String email;

    @NotBlank(message = "La contraseña no puede estar vacía")
    @Size(min = 8, message = "La contraseña debe tener al menos 8 caracteres")
    // Opcional: @Pattern para complejidad, ej. (requiere al menos un número y una mayúscula)
    // @Pattern(regexp = "^(?=.*[0-9])(?=.*[a-z])(?=.*[A-Z])(?=.*[!@#&()–[{}]:;',?/*~$^+=<>]).{8,20}$",
    //          message = "La contraseña debe tener entre 8 y 20 caracteres, e incluir al menos una mayúscula, una minúscula, un número y un carácter especial.")
    private String password;

    // Opcional: Campo para confirmar la contraseña
    // @NotBlank(message = "La confirmación de contraseña no puede estar vacía")
    // private String confirmPassword;
}