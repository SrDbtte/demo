package com.E2P.Exchange.backend.model;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal; // Importa BigDecimal
import java.time.LocalDateTime;

@Entity
@Table(name = "crypto_wallets")
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class CryptoWallet {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "user_id", nullable = false)
    private User user;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private CryptoCurrency currency;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private Blockchain blockchain;

    @Column(nullable = false, unique = true)
    private String address;

    @Column(nullable = false, precision = 19, scale = 8) // Ajusta precision y scale según tus necesidades
    private BigDecimal balance; // ¡Cambiado a BigDecimal!

    private LocalDateTime createdAt;
    private LocalDateTime updatedAt; // Opcional: Para saber cuándo fue la última actualización

    @PrePersist
    protected void onCreate() {
        this.createdAt = LocalDateTime.now();
        this.updatedAt = LocalDateTime.now(); // También inicializa updatedAt
        // Eliminar la lógica de balance aquí. El balance debe ser inicializado por el Builder
        // o por el servicio que crea la billetera, típicamente a BigDecimal.ZERO.
        if (this.balance == null) {
            this.balance = BigDecimal.ZERO; // Fallback, pero idealmente lo setea el builder/service
        }
    }

    @PreUpdate // Opcional: para actualizar la marca de tiempo en cada modificación
    protected void onUpdate() {
        this.updatedAt = LocalDateTime.now();
    }
}