package com.E2P.Exchange.backend.model;

import jakarta.persistence.*;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;
import java.util.HashSet;
import java.util.Set;


@Entity
@Table(name = "users") // Evitar conflicto con la palabra reservada 'user' en algunas DBs
@Data // Genera getters, setters, toString, equals, hashCode
@NoArgsConstructor // Genera constructor sin argumentos
@AllArgsConstructor // Genera constructor con todos los argumentos
@Builder // ¡Añadida esta anotación para usar el método .builder()!
public class User {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(unique = true, nullable = false)
    @NotBlank(message = "El email no puede estar vacío")
    @Email(message = "El email debe tener un formato válido")
    private String email;

    @Column(nullable = false)
    @NotBlank(message = "El hash de la contraseña no puede estar vacío")
    private String passwordHash; // Almacenar el hash de la contraseña

    @Column(nullable = false)
    @NotBlank(message = "El nombre no puede estar vacío")
    private String firstName;

    @Column(nullable = false)
    @NotBlank(message = "El apellido no puede estar vacío")
    private String lastName;

    @Column(unique = true)
    // Validación para RUT chileno (ejemplo básico, puede requerir una expresión más robusta)
    // @Pattern(regexp = "^\\d{1,2}\\.\\d{3}\\.\\d{3}[-][0-9kK]$", message = "El RUT debe tener un formato válido (ej. 12.345.678-9)")
    private String rut; // Para identificación en Chile, puede requerir validación específica

    @ManyToMany(fetch = FetchType.EAGER) // Un usuario puede tener múltiples roles (ej: USER, ADMIN)
    @JoinTable(
            name = "user_roles",
            joinColumns = @JoinColumn(name = "user_id"),
            inverseJoinColumns = @JoinColumn(name = "role_id")
    )
    @Builder.Default // <-- ¡Añade esta anotación!
    private Set<Role> roles = new HashSet<>();

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    @NotNull(message = "El estado del usuario no puede ser nulo")
    private UserStatus status; // PENDIENTE_VERIFICACION, VERIFICADO, SUSPENDIDO, etc.

    private boolean kycVerified; // Indica si la verificación KYC ha sido completada

    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;

    @PrePersist
    protected void onCreate() {
        this.createdAt = LocalDateTime.now();
        this.updatedAt = LocalDateTime.now();
    }

    @PreUpdate
    protected void onUpdate() {
        this.updatedAt = LocalDateTime.now();
    }
}