package com.E2P.Exchange.backend.service;

import com.E2P.Exchange.backend.exception.BlockchainApiException;
import com.E2P.Exchange.backend.exception.InvalidBlockchainResponseException;
import com.E2P.Exchange.backend.exception.UnsupportedBlockchainOrCurrencyException;
import com.E2P.Exchange.backend.model.Blockchain;
import com.E2P.Exchange.backend.model.CryptoCurrency;
import jakarta.annotation.PostConstruct;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.web.reactive.function.client.WebClient;
import reactor.core.publisher.Mono;

import java.math.BigDecimal;
import java.math.BigInteger;
import java.math.RoundingMode;
import java.util.Map;
import java.util.Objects;
import java.util.concurrent.ConcurrentHashMap;


@Service
@Slf4j // Habilita el logger
public class BlockchainEvmApiService {

    private final WebClient webClient;

    @Value("${ethereum.api.url}")
    private String ethereumApiUrl;
    @Value("${ethereum.api.key}")
    private String ethereumApiKey;

    @Value("${bsc.api.url}")
    private String bscApiUrl;
    @Value("${bsc.api.key}")
    private String bscApiKey;

    // Direcciones de contratos y sus decimales (AÑADIDO: DECIMALES EN PROPIEDADES)
    @Value("${crypto.contract.usdt.erc20.address}")
    private String usdtErc20Contract;
    @Value("${crypto.contract.usdt.erc20.decimals}")
    private int usdtErc20Decimals;

    @Value("${crypto.contract.usdc.erc20.address}")
    private String usdcErc20Contract;
    @Value("${crypto.contract.usdc.erc20.decimals}")
    private int usdcErc20Decimals;

    @Value("${crypto.contract.usdt.bep20.address}")
    private String usdtBep20Contract;
    @Value("${crypto.contract.usdt.bep20.decimals}")
    private int usdtBep20Decimals;

    @Value("${crypto.contract.usdc.bep20.address}")
    private String usdcBep20Contract;
    @Value("${crypto.contract.usdc.bep20.decimals}")
    private int usdcBep20Decimals;

    @Value("${crypto.contract.usdt.trc20.address}") // Puede ser String o null si no se usa
    private String usdtTrc20Contract;
    @Value("${crypto.contract.usdt.trc20.decimals:6}") // Valor por defecto si no se define
    private int usdtTrc20Decimals;


    // Mapa para almacenar los decimales de los tokens, para evitar un switch gigante
    private final Map<String, Integer> tokenDecimalsMap = new ConcurrentHashMap<>();

    // Constructor: Asegúrate de que solo haya UNO y esté dentro de la clase.
    public BlockchainEvmApiService(WebClient webClient) {
        this.webClient = webClient;
    }

    // Método que se ejecuta después de la inyección de dependencias
    @PostConstruct // Anotación de Jakarta (anteriormente javax)
    public void init() {
        // Inicializar el mapa de decimales para un acceso más limpio
        tokenDecimalsMap.put(getContractKey(CryptoCurrency.USDT, Blockchain.ETHEREUM), usdtErc20Decimals);
        tokenDecimalsMap.put(getContractKey(CryptoCurrency.USDC, Blockchain.ETHEREUM), usdcErc20Decimals);
        tokenDecimalsMap.put(getContractKey(CryptoCurrency.USDT, Blockchain.BINANCE_SMART_CHAIN), usdtBep20Decimals);
        tokenDecimalsMap.put(getContractKey(CryptoCurrency.USDC, Blockchain.BINANCE_SMART_CHAIN), usdcBep20Decimals);
        // Si Tron se maneja aquí también
        tokenDecimalsMap.put(getContractKey(CryptoCurrency.USDT, Blockchain.TRON), usdtTrc20Contract != null ? usdtTrc20Decimals : 0); // Añadido check para Tron
    }

    private String getContractKey(CryptoCurrency currency, Blockchain blockchain) {
        return currency.name() + "_" + blockchain.name();
    }


    // Método auxiliar para obtener la URL y API Key según la blockchain
    private Map.Entry<String, String> getBlockchainConfig(Blockchain blockchain) {
        return switch (blockchain) {
            case ETHEREUM -> Map.entry(ethereumApiUrl, ethereumApiKey);
            case BINANCE_SMART_CHAIN -> Map.entry(bscApiUrl, bscApiKey);
            case TRON -> Map.entry(usdtTrc20Contract != null ? tronApiUrl : "", usdtTrc20Contract != null ? tronApiKey : ""); // Asumiendo que tronApiUrl y tronApiKey existen
            default -> throw new UnsupportedBlockchainOrCurrencyException("Blockchain no soportada para esta operación EVM: " + blockchain);
        };
    }

    // Método auxiliar para obtener la dirección del contrato del token
    private String getTokenContractAddress(CryptoCurrency currency, Blockchain blockchain) {
        return switch (blockchain) {
            case ETHEREUM -> switch (currency) {
                case USDT -> usdtErc20Contract;
                case USDC -> usdcErc20Contract;
                default -> throw new UnsupportedBlockchainOrCurrencyException("Moneda no soportada en Ethereum: " + currency);
            };
            case BINANCE_SMART_CHAIN -> switch (currency) {
                case USDT -> usdtBep20Contract;
                case USDC -> usdcBep20Contract;
                default -> throw new UnsupportedBlockchainOrCurrencyException("Moneda no soportada en BSC: " + currency);
            };
            case TRON -> (currency == CryptoCurrency.USDT) ? usdtTrc20Contract : null; // Si Tron usa un modelo similar
            default -> throw new UnsupportedBlockchainOrCurrencyException("Combinación de moneda/blockchain no soportada: " + currency + " en " + blockchain);
        };
    }

    /**
     * Obtiene el balance de un token ERC-20/BEP-20 para una dirección de billetera dada.
     * Soporta Ethereum y BSC.
     *
     * @param walletAddress Dirección de la billetera (0x...).
     * @param currency La criptomoneda (USDT, USDC).
     * @param blockchain La blockchain (ETHEREUM, BSC).
     * @return Mono que emite el balance del token.
     */
    public Mono<BigDecimal> getTokenBalance(String walletAddress, CryptoCurrency currency, Blockchain blockchain) {
        String contractAddress = getTokenContractAddress(currency, blockchain);
        if (contractAddress == null || contractAddress.isEmpty()) {
            log.error("Dirección de contrato no encontrada o vacía para {} en {}", currency, blockchain);
            return Mono.error(new UnsupportedBlockchainOrCurrencyException("Dirección de contrato no encontrada para " + currency + " en " + blockchain));
        }

        Integer decimals = tokenDecimalsMap.get(getContractKey(currency, blockchain));
        if (decimals == null) {
            log.error("Decimales no configurados para {} en {}", currency, blockchain);
            return Mono.error(new UnsupportedBlockchainOrCurrencyException("Decimales no configurados para " + currency + " en " + blockchain));
        }

        Map.Entry<String, String> config = getBlockchainConfig(blockchain);
        String apiUrl = config.getKey();
        String apiKey = config.getValue();

        String data = "0x70a08231" + String.format("%064x", new BigInteger(walletAddress.substring(2), 16));

        Map<String, Object> requestBody = Map.of(
                "jsonrpc", "2.0",
                "method", "eth_call",
                "params", new Object[]{
                        Map.of(
                                "to", contractAddress,
                                "data", data
                        ),
                        "latest"
                },
                "id", 1
        );

        return webClient.post()
                .uri(apiUrl)
                .header("Content-Type", "application/json")
                .header("x-api-key", Objects.requireNonNullElse(apiKey, ""))
                .bodyValue(requestBody)
                .retrieve()
                .bodyToMono(Map.class)
                .map(response -> {
                    String result = (String) response.get("result");
                    if (result != null && result.startsWith("0x")) {
                        BigInteger balanceRaw = new BigInteger(result.substring(2), 16);
                        // Usar los decimales configurados
                        return new BigDecimal(balanceRaw)
                                .divide(BigDecimal.valueOf(Math.pow(10, decimals)), decimals, RoundingMode.HALF_UP);
                    }
                    Map<String, Object> error = (Map<String, Object>) response.get("error");
                    if (error != null) {
                        log.error("Error al obtener balance de {}: {}", walletAddress, error.get("message"));
                        throw new BlockchainApiException("Error de API al obtener balance: " + error.get("message"));
                    }
                    log.error("Respuesta inesperada al obtener balance de {}: {}", walletAddress, response);
                    throw new InvalidBlockchainResponseException("Respuesta inesperada de la API de blockchain.");
                })
                .doOnError(e -> log.error("Error en getTokenBalance para {}-{}-{}: {}", walletAddress, currency, blockchain, e.getMessage()));
    }


    /**
     * Envía una transacción EVM cruda y firmada a la red (Ethereum o BSC).
     * Esto requiere que la transacción haya sido firmada fuera de este servicio.
     *
     * @param signedTxHex Transacción firmada en formato hexadecimal.
     * @param blockchain La blockchain (ETHEREUM, BSC).
     * @return Mono que emite el hash de la transacción.
     */
    public Mono<String> broadcastSignedTransaction(String signedTxHex, Blockchain blockchain) {
        Map.Entry<String, String> config = getBlockchainConfig(blockchain);
        String apiUrl = config.getKey();
        String apiKey = config.getValue();

        Map<String, Object> requestBody = Map.of(
                "jsonrpc", "2.0",
                "method", "eth_sendRawTransaction",
                "params", new Object[]{signedTxHex},
                "id", 1
        );

        return webClient.post()
                .uri(apiUrl)
                .header("Content-Type", "application/json")
                .header("x-api-key", Objects.requireNonNullElse(apiKey, ""))
                .bodyValue(requestBody)
                .retrieve()
                .bodyToMono(Map.class)
                .map(response -> {
                    String txHash = (String) response.get("result");
                    if (txHash == null) {
                        Map<String, Object> error = (Map<String, Object>) response.get("error");
                        if (error != null) {
                            log.error("Error de API al enviar transacción: {}", error.get("message"));
                            throw new BlockchainApiException("Error al enviar transacción: " + error.get("message"));
                        }
                        log.error("Respuesta inesperada al enviar transacción: {}", response);
                        throw new InvalidBlockchainResponseException("Respuesta inesperada al enviar transacción.");
                    }
                    log.info("Transacción enviada exitosamente. Hash: {}", txHash);
                    return txHash;
                })
                .doOnError(e -> log.error("Error en broadcastSignedTransaction para {}: {}", blockchain, e.getMessage()));
    }

    // Consideraciones clave y recomendaciones de implementación (Mantener estos comentarios o documentación externa)
    // 1. Generación de Direcciones: Necesitarías una librería como web3j para generar pares de claves públicas/privadas off-chain
    //    o usar un servicio de custodia.
    // 2. Monitoreo de Depósitos:
    //    a) Webhooks: ¡La mejor opción! Configurar webhooks con proveedores de API (Alchemy, QuickNode) para notificaciones.
    //    b) Eventos de Contrato: Suscribirse a eventos 'Transfer' para detectar interacciones con el contrato USDT/USDC.
    // 3. Firma de Transacciones: MUY IMPORTANTE. Nunca manejes claves privadas en un entorno de producción directamente.
    //    Usa un HSM o un servicio de custodia de terceros.
    // 4. Gas Fees: Tu sistema debe tener una estrategia para gestionar las tarifas de gas (ETH/BNB/TRX).
    // 5. Reintentos y Manejo de Errores: Implementa reintentos con backoff para interacciones blockchain que puedan fallar.
    // 6. Tolerancia a Fallos: Considera redundancia de proveedores de API (por ejemplo, tener un proveedor primario y uno de respaldo).

    // Nuevos campos para la configuración de Tron, si no los tenías ya
    @Value("${tron.api.url:}") // Valor por defecto vacío si no se define
    private String tronApiUrl;
    @Value("${tron.api.key:}") // Valor por defecto vacío si no se define
    private String tronApiKey;
}
