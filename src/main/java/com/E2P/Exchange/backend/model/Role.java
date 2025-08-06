package com.E2P.Exchange.backend.model;

import jakarta.persistence.*;
import jakarta.validation.constraints.NotBlank; // Importar para validación
import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.AllArgsConstructor;
import lombok.Builder; // Importar Lombok Builder

@Entity
@Table(name = "roles")
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder // Añadido para el patrón builder
public class Role {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(unique = true, nullable = false)
    @NotBlank(message = "El nombre del rol no puede estar vacío") // Añadida validación a nivel de Java
    private String name; // Ej. "ROLE_USER", "ROLE_ADMIN"
}