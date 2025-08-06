package com.E2P.Exchange.backend.model;

import lombok.Getter; // Importa la anotación Getter de Lombok

@Getter // Anotación de Lombok para generar getters automáticamente
public enum TransactionType {

    BUY("Comprar Cripto"),           // El usuario compra cripto (paga fiat, recibe cripto)
    SELL("Vender Cripto"),          // El usuario vende cripto (envía cripto, recibe fiat)
    OTC_BUY("Comprar Cripto (OTC)"), // Compra de cripto vía OTC
    OTC_SELL("Vender Cripto (OTC)");// Venta de cripto vía OTC

    private final String displayName;

    // Constructor del enum
    TransactionType(String displayName) {
        this.displayName = displayName;
    }

    // Puedes añadir más métodos de utilidad aquí si son necesarios
}