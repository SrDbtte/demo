package com.E2P.Exchange.backend.model;

import lombok.Getter; // Para generar los getters automáticamente
import java.util.List;
import static com.E2P.Exchange.backend.model.Blockchain.*; // Importar estáticamente para mayor concisión

@Getter // Anotación de Lombok para generar getters para los atributos
public enum CryptoCurrency {

    USDT("Tether", 6, List.of(ETHEREUM, TRON, POLYGON, BINANCE_SMART_CHAIN)),
    USDC("USD Coin", 6, List.of(ETHEREUM, POLYGON, BINANCE_SMART_CHAIN));
    // DAI("Dai", 18, List.of(ETHEREUM, POLYGON)); // Ejemplo si se añade DAI

    private final String fullName;
    private final int decimals; // Precisión de la criptomoneda (cantidad de decimales)
    private final List<Blockchain> supportedBlockchains; // Lista de blockchains donde esta moneda es compatible

    CryptoCurrency(String fullName, int decimals, List<Blockchain> supportedBlockchains) {
        this.fullName = fullName;
        this.decimals = decimals;
        this.supportedBlockchains = supportedBlockchains;
    }

    /**
     * Verifica si esta criptomoneda es compatible con la blockchain especificada.
     * @param blockchain La blockchain a verificar.
     * @return true si es compatible, false en caso contrario.
     */
    public boolean supportsBlockchain(Blockchain blockchain) {
        return this.supportedBlockchains.contains(blockchain);
    }
}