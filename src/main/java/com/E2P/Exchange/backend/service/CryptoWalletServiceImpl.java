package com.E2P.Exchange.backend.service;

import com.E2P.Exchange.backend.model.Blockchain;
import com.E2P.Exchange.backend.model.CryptoCurrency;
import com.E2P.Exchange.backend.model.CryptoWallet;
import com.E2P.Exchange.backend.model.User;
import com.E2P.Exchange.backend.repository.CryptoWalletRepository;
import com.E2P.Exchange.backend.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal; // ¡Asegúrate de importar esto para BigDecimal.ZERO!
import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class CryptoWalletServiceImpl implements CryptoWalletService {

    private final CryptoWalletRepository cryptoWalletRepository;
    private final UserRepository userRepository;

    @Transactional
    @Override
    public CryptoWallet createWalletForUser(Long userId, CryptoCurrency currency, Blockchain blockchain) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new IllegalArgumentException("Usuario no encontrado con ID: " + userId));

        Optional<CryptoWallet> existingWallet = cryptoWalletRepository.findByUserAndCurrencyAndBlockchain(user, currency, blockchain);
        if (existingWallet.isPresent()) {
            throw new IllegalStateException("El usuario ya tiene una billetera " + currency + " en " + blockchain);
        }

        String generatedAddress;
        if (blockchain == Blockchain.ETHEREUM || blockchain == Blockchain.BINANCE_SMART_CHAIN) {
            generatedAddress = "0x" + UUID.randomUUID().toString().replace("-", "");
        } else if (blockchain == Blockchain.TRON) {
            generatedAddress = "T" + UUID.randomUUID().toString().replace("-", "");
        } else {
            throw new UnsupportedOperationException("Generación de dirección no soportada para la blockchain: " + blockchain);
        }

        CryptoWallet newWallet = CryptoWallet.builder()
                .user(user)
                .currency(currency)
                .blockchain(blockchain)
                .address(generatedAddress)
                .balance(BigDecimal.ZERO) // Usa BigDecimal.ZERO para el saldo inicial
                .build();

        return cryptoWalletRepository.save(newWallet);
    }

    @Override
    public List<CryptoWallet> getUserWallets(Long userId) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new IllegalArgumentException("Usuario no encontrado con ID: " + userId));
        return cryptoWalletRepository.findByUser(user);
    }

    @Override
    public Optional<CryptoWallet> getWalletById(Long id) {
        return cryptoWalletRepository.findById(id);
    }

    @Override
    public Optional<CryptoWallet> getWalletByAddress(String address) {
        return cryptoWalletRepository.findByAddress(address);
    }


    /**
     * Busca la billetera de un usuario para una criptomoneda y blockchain específicas.
     * Esta es la implementación del método declarado en la interfaz CryptoWalletService.
     * @param userId El ID del usuario.
     * @param currency La criptomoneda.
     * @param blockchain La blockchain asociada.
     * @return Un Optional que contiene la CryptoWallet si se encuentra, o vacío si no.
     */
    @Override // Esta anotación indica que implementa un método de la interfaz
    @Transactional(readOnly = true) // Es una operación de solo lectura
    public Optional<CryptoWallet> getWalletForUserByCurrencyAndBlockchain(
            Long userId,
            CryptoCurrency currency,
            Blockchain blockchain) {

        // Primero, obtenemos la entidad User por su ID
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new IllegalArgumentException("Usuario no encontrado con ID: " + userId)); // O una UserNotFoundException más específica

        // Luego, usamos el método del repositorio para encontrar la billetera
        return cryptoWalletRepository.findByUserAndCurrencyAndBlockchain(user, currency, blockchain);
    }

    // Opcional: Si planeas usar la lógica de "encontrar o crear", puedes añadir este método también.
    // Asegúrate de que este método también esté declarado en la interfaz CryptoWalletService si lo añades.
    // @Transactional
    // @Override
    // public CryptoWallet findOrCreateWallet(Long userId, CryptoCurrency currency, Blockchain blockchain) {
    //     return getWalletForUserByCurrencyAndBlockchain(userId, currency, blockchain)
    //         .orElseGet(() -> {
    //             User user = userRepository.findById(userId)
    //                 .orElseThrow(() -> new IllegalArgumentException("Usuario no encontrado para crear billetera: " + userId));
    //
    //             String generatedAddress;
    //             if (blockchain == Blockchain.ETHEREUM || blockchain == Blockchain.BSC) {
    //                 generatedAddress = "0x" + UUID.randomUUID().toString().replace("-", "");
    //             } else if (blockchain == Blockchain.TRON) {
    //                 generatedAddress = "T" + UUID.randomUUID().toString().replace("-", "");
    //             } else {
    //                 throw new UnsupportedOperationException("Generación de dirección no soportada para la blockchain: " + blockchain);
    //             }
    //
    //             CryptoWallet newWallet = CryptoWallet.builder()
    //                 .user(user)
    //                 .currency(currency)
    //                 .blockchain(blockchain)
    //                 .address(generatedAddress)
    //                 .balance(BigDecimal.ZERO)
    //                 .build();
    //             return cryptoWalletRepository.save(newWallet);
    //         });
    // }
}