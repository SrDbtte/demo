package com.E2P.Exchange.backend.model;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Builder; // Added this import
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.Set;

@Entity
@Table(name = "otc_deals")
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder // Added @Builder annotation
public class OtcDeal {

    private Blockchain blockchain;

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "initiator_user_id", nullable = false)
    private User initiatorUser; // The user who proposed the OTC agreement

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private TransactionType type; // BUY, SELL (from the *initiator's* perspective)

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private CryptoCurrency cryptoCurrency; // USDT, USDC

    @Column(nullable = false, precision = 19, scale = 8)
    private BigDecimal cryptoAmount; // Agreed crypto amount

    @Column(nullable = false, precision = 19, scale = 2) // Typically 2 for fiat
    private BigDecimal fiatAmount; // Agreed fiat amount

    @Column(nullable = false, precision = 19, scale = 8) // Exchange rate precision can be high
    private BigDecimal agreedExchangeRate; // Agreed exchange rate for this deal

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private OtcDealStatus status; // PENDING_ACCEPTANCE, ACCEPTED, REJECTED, EXPIRED, COMPLETED

    private LocalDateTime proposalTime; // When it was proposed
    private LocalDateTime acceptanceTime; // When it was accepted (set by service when status changes)
    private LocalDateTime expiryTime; // When the offer expires if not accepted

    // Relation to associated transactions.
    // Reconsider CascadeType.ALL and orphanRemoval=true based on Transaction lifecycle.
    // If an OtcDeal leads to *one* definitive Transaction, a @OneToOne relationship
    // from Transaction back to OtcDeal might be cleaner if Transaction is the "child".
    // Or if OtcDeal is deleted, Transactions might need to be kept for audit.
    // For now, keeping as Set<Transaction> but flagging the cascade.
    @OneToMany(mappedBy = "otcDeal") // Consider removing cascade = CascadeType.ALL, orphanRemoval = true if Transactions should persist independently or be managed explicitly.
    private Set<Transaction> associatedTransactions;

    @PrePersist
    protected void onCreate() {
        this.proposalTime = LocalDateTime.now();
        // status should typically be set by the service, not defaulted here,
        // unless PENDING_ACCEPTANCE is truly the only initial state for *all* creations.
        if (this.status == null) {
            this.status = OtcDealStatus.PENDING_ACCEPTANCE; // Example default if not set by builder
        }
    }

    // No @PreUpdate for acceptanceTime, as it's a specific business event.
    // Set acceptanceTime explicitly in your OtcService when accepting a deal.
}