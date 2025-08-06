package com.E2P.Exchange.backend.model;

import lombok.Getter; // Importa la anotación Getter de Lombok

@Getter // Anotación de Lombok para generar getters automáticamente
public enum UserStatus {

    // Nombres de los estados, nombre legible para el usuario y si es un estado activo
    PENDING_VERIFICATION("Verificación Pendiente", false), // Cuenta recién creada, esperando verificación (ej. email)
    VERIFIED("Verificado", true),                     // Cuenta activa y verificada
    SUSPENDED("Suspendido", false),                   // Cuenta temporalmente inhabilitada (ej. por actividad sospechosa)
    BLOCKED("Bloqueado", false);                      // Cuenta permanentemente inhabilitada

    private final String displayName;
    private final boolean isActive; // Indica si el usuario en este estado puede operar en la plataforma

    // Constructor del enum
    UserStatus(String displayName, boolean isActive) {
        this.displayName = displayName;
        this.isActive = isActive;
    }

    // Puedes añadir más métodos de utilidad aquí si son necesarios
}