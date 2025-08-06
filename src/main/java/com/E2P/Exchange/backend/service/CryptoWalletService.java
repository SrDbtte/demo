package com.E2P.Exchange.backend.service;

import com.E2P.Exchange.backend.model.Blockchain;
import com.E2P.Exchange.backend.model.CryptoCurrency;
import com.E2P.Exchange.backend.model.CryptoWallet;

import java.util.List;
import java.util.Optional;

/**
 * Interfaz de servicio para la gestión de billeteras de criptomonedas.
 * Define las operaciones disponibles para crear, consultar y administrar
 * las billeteras de los usuarios.
 */
public interface CryptoWalletService {

    /**
     * Crea una nueva billetera de criptomoneda para un usuario específico.
     *
     * @param userId El ID del usuario para quien se creará la billetera.
     * @param currency La criptomoneda para la cual se crea la billetera (ej., BITCOIN, ETHEREUM).
     * @param blockchain La blockchain asociada a la billetera (ej., BITCOIN, ETHEREUM, BSC).
     * @return La billetera de criptomoneda recién creada.
     * @throws IllegalArgumentException Si el usuario no es encontrado.
     * @throws IllegalStateException Si el usuario ya tiene una billetera para esa moneda y blockchain.
     * @throws UnsupportedOperationException Si la blockchain especificada no está soportada para la generación de direcciones.
     */
    CryptoWallet createWalletForUser(Long userId, CryptoCurrency currency, Blockchain blockchain);

    /**
     * Obtiene una lista de todas las billeteras de criptomoneda de un usuario.
     *
     * @param userId El ID del usuario cuyas billeteras se desean obtener.
     * @return Una lista de las billeteras de criptomoneda del usuario.
     * @throws IllegalArgumentException Si el usuario no es encontrado.
     */
    List<CryptoWallet> getUserWallets(Long userId);

    /**
     * Obtiene una billetera de criptomoneda por su ID.
     *
     * @param id El ID de la billetera.
     * @return Un {@link Optional} que contiene la billetera si se encuentra, o vacío si no.
     */
    Optional<CryptoWallet> getWalletById(Long id);

    /**
     * Obtiene una billetera de criptomoneda por su dirección única.
     *
     * @param address La dirección de la billetera.
     * @return Un {@link Optional} que contiene la billetera si se encuentra, o vacío si no.
     */
    Optional<CryptoWallet> getWalletByAddress(String address);

    /**
     * Busca la billetera de un usuario para una criptomoneda y blockchain específicas.
     * Este método es el que se requiere en TransactionService.
     *
     * @param userId El ID del usuario.
     * @param currency La criptomoneda.
     * @param blockchain La blockchain asociada.
     * @return Un {@link Optional} que contiene la CryptoWallet si se encuentra, o vacío si no.
     */
    Optional<CryptoWallet> getWalletForUserByCurrencyAndBlockchain(Long userId, CryptoCurrency currency, Blockchain blockchain);

    // Opcional: Si vas a usar la lógica de "encontrar o crear" desde TransactionService,
    // también podrías añadir este método a la interfaz:
    // CryptoWallet findOrCreateWallet(Long userId, CryptoCurrency currency, Blockchain blockchain);
}