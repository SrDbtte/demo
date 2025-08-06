package com.E2P.Exchange.backend.model;

import lombok.Getter; // Para generar getters automáticamente

@Getter // Anotación de Lombok para generar un getter para los atributos
public enum Blockchain {

    // Nombres unificados y consistentes
    ETHEREUM("Ethereum", "ERC-20"), // Red principal para tokens ERC-20
    TRON("Tron", "TRC-20"),         // Red principal para tokens TRC-20
    POLYGON("Polygon", "ERC-20"),   // Polygon es compatible con ERC-20
    BINANCE_SMART_CHAIN("Binance Smart Chain", "BEP-20"); // Renombrado de BSC a algo más descriptivo

    // Atributos adicionales para cada constante del enum
    private final String displayName; // Nombre legible para el usuario
    private final String tokenStandard; // Estándar de token común en esta blockchain (opcional, si es relevante)

    // Constructor del enum
    Blockchain(String displayName, String tokenStandard) {
        this.displayName = displayName;
        this.tokenStandard = tokenStandard;
    }

    // Puedes añadir más lógica o getters si es necesario, por ejemplo:
    // private final int chainId; // Si necesitas el Chain ID

    // Si necesitas un método para obtener el estándar de token (o null si no aplica directamente)
    // public String getTokenStandard() {
    //     return tokenStandard;
    // }
}