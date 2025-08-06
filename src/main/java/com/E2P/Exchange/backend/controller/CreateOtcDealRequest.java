package com.E2P.Exchange.backend.controller;

import com.E2P.Exchange.backend.model.Blockchain;
import com.E2P.Exchange.backend.model.CryptoCurrency;
import com.E2P.Exchange.backend.model.TransactionType;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Future;
import jakarta.validation.constraints.NotNull;

import java.math.BigDecimal;
import java.time.LocalDateTime;

public record CreateOtcDealRequest(

        @NotNull(message = "Blockchain cannot be null") // <--- ¡AÑADE ESTE CAMPO!
        Blockchain blockchain, // <--- ¡ESTE ES EL CAMPO QUE FALTABA!
        @NotNull(message = "Transaction type cannot be null")
        TransactionType type,
        @NotNull(message = "Crypto currency cannot be null")
        CryptoCurrency cryptoCurrency,
        @NotNull(message = "Crypto amount cannot be null")
        @DecimalMin(value = "0.00000001", message = "Crypto amount must be positive") // Ejemplo, ajusta la precisión
        BigDecimal cryptoAmount,
        @NotNull(message = "Fiat amount cannot be null")
        @DecimalMin(value = "0.01", message = "Fiat amount must be positive") // Ejemplo
        BigDecimal fiatAmount,
        @NotNull(message = "Agreed exchange rate cannot be null")
        @DecimalMin(value = "0.00000001", message = "Exchange rate must be positive")
        BigDecimal agreedExchangeRate,
        @NotNull(message = "Expiry time cannot be null")
        @Future(message = "Expiry time must be in the future") // Asegura que la oferta no expire en el pasado
        LocalDateTime expiryTime
) {}