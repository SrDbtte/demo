package com.E2P.Exchange.backend.model;

import lombok.Getter; // Importa la anotación Getter de Lombok

@Getter // Anotación de Lombok para generar getters automáticamente
public enum TransactionStatus {

    // Nombres de los estados, display name amigable y si es un estado terminal
    INITIATED("Iniciada", false), // Transacción recién creada

    PENDING_CONFIRMATION("Pendiente Confirmación", false), // Nuevo estado para cuando se ha recibido algo pero se necesita verificación o procesamiento adicional
    PENDING_CRYPTO_DEPOSIT("Pendiente Depósito Cripto", false), // Esperando que el usuario envíe cripto (para SELL o OTC_SELL)
    CRYPTO_RECEIVED("Cripto Recibida", false), // Cripto recibido, pendiente de procesar el pago fiat

    PENDING_FIAT_PAYMENT("Pendiente Pago Fiat", false), // Esperando que el usuario envíe fiat (para BUY o OTC_BUY)
    FIAT_RECEIVED("Fiat Recibido", false), // Fiat recibido, pendiente de enviar cripto al usuario

    PENDING_CUSTODIAL_SEND("Envío Cripto Pendiente", false), // Cripto enviado al cliente (para BUY o OTC_BUY), pendiente de confirmación blockchain
    PENDING_FIAT_PAYMENT_SEND("Envío Fiat Pendiente", false), // Fiat en proceso de ser enviado al usuario (para ventas)

    COMPLETED("Completada", true), // Transacción finalizada con éxito
    CANCELLED("Cancelada", true), // Transacción cancelada por el usuario o el sistema
    FAILED("Fallida", true); // Transacción fallida por algún error


    private final String displayName;
    private final boolean isTerminal;

    // Constructor del enum
    TransactionStatus(String displayName, boolean isTerminal) {
        this.displayName = displayName;
        this.isTerminal = isTerminal;
    }

    // Puedes añadir más métodos de utilidad aquí si son necesarios
}
