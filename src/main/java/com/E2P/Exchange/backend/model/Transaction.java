package com.E2P.Exchange.backend.model;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Builder; // Importa Lombok Builder
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Entity
@Table(name = "transactions")
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder // ¡Añadido @Builder aquí!
public class Transaction {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "user_id", nullable = false)
    private User user; // El usuario que inicia la transacción

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private TransactionType type; // BUY, SELL, OTC_BUY, OTC_SELL

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private CryptoCurrency cryptoCurrency; // USDT, USDC

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private Blockchain blockchain; // Blockchain de la transacción cripto

    @Column(nullable = false, precision = 19, scale = 8) // Precisión para montos cripto (ej. 8 decimales)
    private BigDecimal cryptoAmount; // Cantidad de USDT/USDC

    @Column(nullable = false, precision = 19, scale = 2) // Precisión para montos fiat (ej. 2 decimales para CLP)
    private BigDecimal fiatAmount; // Cantidad en moneda fiat (CLP)

    @Column(nullable = false, precision = 19, scale = 8) // Precisión para tasas de cambio
    private BigDecimal exchangeRate; // Tasa de cambio usada (CLP/USDT)

    @Column(length = 255) // Puede ser nulo hasta que la cripto se envía/recibe
    private String cryptoTransactionHash; // Hash de la transacción en blockchain

    @Column(length = 255) // Puede ser nulo hasta que el pago fiat se confirma
    private String fiatPaymentReference; // ID o referencia del pago fiat

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private TransactionStatus status; // PENDING_DEPOSIT_CRYPTO, PENDING_PAYMENT_FIAT, COMPLETED, CANCELLED, etc.

    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
    private LocalDateTime completedAt; // Se establece en el servicio cuando la transacción se completa

    // Campo específico para OTC, si aplica
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "otc_deal_id") // Este campo puede ser nulo si no es una transacción OTC
    private OtcDeal otcDeal;

    // Este campo se usaría para la dirección a la que el usuario debe enviar las criptomonedas
    // en una transacción de compra OTC o de venta directa de criptos.
    @Column(length = 255) // La longitud de una dirección de blockchain puede variar
    private String depositAddress; // La dirección de la billetera a la que se deben enviar las criptomonedas
    // -------------------------

    @PrePersist
    protected void onCreate() {
        this.createdAt = LocalDateTime.now();
        this.updatedAt = LocalDateTime.now();
        // El estado y otros campos deben ser inicializados por el servicio o el builder.
    }

    @PreUpdate
    protected void onUpdate() {
        this.updatedAt = LocalDateTime.now();
        // completedAt se establecerá explícitamente en el servicio cuando la transacción finalice
    }
}