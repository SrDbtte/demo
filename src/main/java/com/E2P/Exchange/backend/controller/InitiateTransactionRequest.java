package com.E2P.Exchange.backend.controller; // O mover a un paquete 'dto'

import com.E2P.Exchange.backend.model.Blockchain;
import com.E2P.Exchange.backend.model.CryptoCurrency;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import java.math.BigDecimal;

public record InitiateTransactionRequest(
        @NotNull(message = "Currency cannot be null")
        CryptoCurrency currency,
        @NotNull(message = "Blockchain cannot be null")
        Blockchain blockchain,
        @NotNull(message = "Amount cannot be null")
        @DecimalMin(value = "0.00000001", message = "Amount must be positive")
        BigDecimal amount,
        @NotNull(message = "Exchange rate cannot be null")
        @DecimalMin(value = "0.00000001", message = "Exchange rate must be positive")
        BigDecimal exchangeRate,
        @NotBlank(message = "Transaction type cannot be empty")
        @Pattern(regexp = "BUY|SELL", message = "Transaction type must be 'BUY' or 'SELL'") // Valida el tipo
        String type
) {}
