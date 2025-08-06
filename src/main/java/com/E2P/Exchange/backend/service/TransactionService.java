package com.E2P.Exchange.backend.service;

import com.E2P.Exchange.backend.exception.InvalidTransactionStateException;
import com.E2P.Exchange.backend.exception.ResourceNotFoundException;
import com.E2P.Exchange.backend.model.*;
import com.E2P.Exchange.backend.repository.TransactionRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import reactor.core.publisher.Mono;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDateTime;
import java.util.Optional;
import java.util.UUID;


@Service
public class TransactionService {

    private static final Logger logger = LoggerFactory.getLogger(TransactionService.class);

    private final TransactionRepository transactionRepository;
    private final UserService userService;
    private final CryptoWalletService cryptoWalletService;
    private final BlockchainEvmApiService blockchainEvmApiService;
    // private final TronApiService tronApiService; // Si mantienes un servicio separado para Tron

    public TransactionService(TransactionRepository transactionRepository,
                              UserService userService,
                              CryptoWalletService cryptoWalletService,
                              BlockchainEvmApiService blockchainEvmApiService) { // , TronApiService tronApiService
        this.transactionRepository = transactionRepository;
        this.userService = userService;
        this.cryptoWalletService = cryptoWalletService;
        this.blockchainEvmApiService = blockchainEvmApiService;
        // this.tronApiService = tronApiService;
    }

    @Transactional
    public Transaction initiateBuyTransaction(Long userId, CryptoCurrency currency, Blockchain blockchain, BigDecimal fiatAmount, BigDecimal exchangeRate) {
        logger.info("Iniciando transacción de compra para usuario {}. Moneda: {}, Blockchain: {}, Fiat: {}, Tasa: {}",
                userId, currency, blockchain, fiatAmount, exchangeRate);

        User user = userService.findUserById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("Usuario no encontrado con ID: " + userId));

        // Validaciones de elegibilidad del usuario
        if (!user.isKycVerified()) {
            logger.warn("Usuario {} intentó iniciar transacción de compra sin KYC verificado.", userId);
            throw new InvalidTransactionStateException("El usuario debe completar la verificación KYC para realizar transacciones.");
        }
        if (user.getStatus() != UserStatus.VERIFIED) {
            logger.warn("Usuario {} intentó iniciar transacción de compra con estado {}. Se requiere VERIFIED.", userId, user.getStatus());
            throw new InvalidTransactionStateException("El estado del usuario no permite transacciones. Estado actual: " + user.getStatus());
        }

        // Validaciones de montos y tasas
        if (fiatAmount == null || fiatAmount.compareTo(BigDecimal.ZERO) <= 0 ||
                exchangeRate == null || exchangeRate.compareTo(BigDecimal.ZERO) <= 0) {
            logger.warn("Montos o tasa inválidos para transacción de compra. Fiat: {}, Tasa: {}", fiatAmount, exchangeRate);
            throw new IllegalArgumentException("El monto fiat y la tasa de cambio deben ser valores positivos.");
        }

        BigDecimal cryptoAmount = fiatAmount.divide(exchangeRate, 8, RoundingMode.HALF_UP); // 8 decimales para precisión cripto

        Transaction transaction = Transaction.builder() // Usar builder si tu Transaction lo tiene
                .user(user)
                .type(TransactionType.BUY)
                .cryptoCurrency(currency)
                .blockchain(blockchain)
                .fiatAmount(fiatAmount)
                .cryptoAmount(cryptoAmount)
                .exchangeRate(exchangeRate)
                .status(TransactionStatus.PENDING_FIAT_PAYMENT) // Esperando el pago fiat del usuario
                .createdAt(LocalDateTime.now())
                .build();

        Transaction savedTransaction = transactionRepository.save(transaction);
        logger.info("Transacción de compra iniciada para usuario {}. ID: {}. Estado: {}", userId, savedTransaction.getId(), savedTransaction.getStatus());
        return savedTransaction;
    }

    @Transactional
    public Transaction initiateSellTransaction(Long userId, CryptoCurrency currency, Blockchain blockchain, BigDecimal cryptoAmount, BigDecimal exchangeRate) {
        logger.info("Iniciando transacción de venta para usuario {}. Moneda: {}, Blockchain: {}, Cripto: {}, Tasa: {}",
                userId, currency, blockchain, cryptoAmount, exchangeRate);

        User user = userService.findUserById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("Usuario no encontrado con ID: " + userId));

        // Validaciones de elegibilidad del usuario
        if (!user.isKycVerified()) {
            logger.warn("Usuario {} intentó iniciar transacción de venta sin KYC verificado.", userId);
            throw new InvalidTransactionStateException("El usuario debe completar la verificación KYC para realizar transacciones.");
        }
        if (user.getStatus() != UserStatus.VERIFIED) {
            logger.warn("Usuario {} intentó iniciar transacción de venta con estado {}. Se requiere VERIFIED.", userId, user.getStatus());
            throw new InvalidTransactionStateException("El estado del usuario no permite transacciones. Estado actual: " + user.getStatus());
        }

        // Validaciones de montos y tasas
        if (cryptoAmount == null || cryptoAmount.compareTo(BigDecimal.ZERO) <= 0 ||
                exchangeRate == null || exchangeRate.compareTo(BigDecimal.ZERO) <= 0) {
            logger.warn("Montos o tasa inválidos para transacción de venta. Cripto: {}, Tasa: {}", cryptoAmount, exchangeRate);
            throw new IllegalArgumentException("El monto cripto y la tasa de cambio deben ser positivos.");
        }

        BigDecimal fiatAmount = cryptoAmount.multiply(exchangeRate).setScale(2, RoundingMode.HALF_UP); // 2 decimales para fiat

        // **CORRECCIÓN CLAVE: Obtener o crear una ÚNICA billetera de depósito por usuario/moneda/blockchain.**
        // Esto asume que CryptoWalletService.createWalletForUser genera una dirección real y es idempotente
        // si ya existe una billetera para esa combinación.
        CryptoWallet depositWallet = cryptoWalletService.getWalletForUserByCurrencyAndBlockchain(userId, currency, blockchain)
                .orElseGet(() -> {
                    logger.info("Creando nueva billetera de depósito para usuario {} en {} para {}.", userId, blockchain, currency);
                    return cryptoWalletService.createWalletForUser(userId, currency, blockchain);
                });

        if (depositWallet == null || depositWallet.getAddress() == null || depositWallet.getAddress().isEmpty()) {
            logger.error("No se pudo obtener o crear una dirección de depósito válida para usuario {} en {} para {}.", userId, blockchain, currency);
            throw new InvalidTransactionStateException("Error al generar/obtener dirección de depósito. Contacte a soporte.");
        }


        Transaction transaction = Transaction.builder() // Usar builder si tu Transaction lo tiene
                .user(user)
                .type(TransactionType.SELL)
                .cryptoCurrency(currency)
                .blockchain(blockchain)
                .fiatAmount(fiatAmount)
                .cryptoAmount(cryptoAmount)
                .exchangeRate(exchangeRate)
                .status(TransactionStatus.PENDING_CRYPTO_DEPOSIT) // Esperando el depósito cripto del usuario
                .createdAt(LocalDateTime.now())
                .depositAddress(depositWallet.getAddress()) // Asignar la dirección de depósito real
                .build();

        Transaction savedTransaction = transactionRepository.save(transaction);
        logger.info("Transacción de venta iniciada para usuario {}. ID: {}. Billetera de depósito: {}. Estado: {}",
                userId, savedTransaction.getId(), depositWallet.getAddress(), savedTransaction.getStatus());
        return savedTransaction;
    }


    @Transactional
    public Transaction updateTransactionFiatPaymentReceived(Long transactionId, String paymentReference) {
        logger.info("Actualizando transacción {} a FIAT_RECEIVED con referencia: {}", transactionId, paymentReference);
        Transaction transaction = transactionRepository.findById(transactionId)
                .orElseThrow(() -> new ResourceNotFoundException("Transacción no encontrada con ID: " + transactionId));

        if (transaction.getStatus() != TransactionStatus.PENDING_FIAT_PAYMENT) {
            logger.warn("Intento de actualizar pago fiat para transacción {} en estado incorrecto: {}. Se requiere PENDING_FIAT_PAYMENT.", transactionId, transaction.getStatus());
            throw new InvalidTransactionStateException("La transacción no está en el estado correcto para recibir pago fiat.");
        }

        transaction.setFiatPaymentReference(paymentReference);
        transaction.setStatus(TransactionStatus.FIAT_RECEIVED); // Fiat recibido, ahora hay que enviar cripto
        transaction.setUpdatedAt(LocalDateTime.now());

        Transaction updatedTransaction = transactionRepository.save(transaction);
        logger.info("Transacción {} actualizada a FIAT_RECEIVED. Referencia: {}", transactionId, paymentReference);

        // Lógica para el envío de cripto: Debería ser disparada por un event listener o job
        // Aquí solo se emite un log, la acción real la haría un componente separado
        logger.info("Disparando procesamiento de envío de cripto para transacción {}", transactionId);
        // Ej: EventPublisher.publish(new CryptoSendRequestedEvent(transactionId));
        return updatedTransaction;
    }


    @Transactional
    public Transaction updateTransactionCryptoReceived(Long transactionId, String cryptoTransactionHash) {
        logger.info("Actualizando transacción {} a CRYPTO_RECEIVED con hash: {}", transactionId, cryptoTransactionHash);
        Transaction transaction = transactionRepository.findById(transactionId)
                .orElseThrow(() -> new ResourceNotFoundException("Transacción no encontrada con ID: " + transactionId));

        if (transaction.getStatus() != TransactionStatus.PENDING_CRYPTO_DEPOSIT) {
            logger.warn("Intento de actualizar depósito cripto para transacción {} en estado incorrecto: {}. Se requiere PENDING_CRYPTO_DEPOSIT.", transactionId, transaction.getStatus());
            throw new InvalidTransactionStateException("La transacción no está en el estado correcto para recibir cripto.");
        }

        transaction.setCryptoTransactionHash(cryptoTransactionHash);
        transaction.setStatus(TransactionStatus.CRYPTO_RECEIVED); // Cripto recibido, ahora hay que enviar fiat
        transaction.setUpdatedAt(LocalDateTime.now());

        Transaction updatedTransaction = transactionRepository.save(transaction);
        logger.info("Transacción {} actualizada a CRYPTO_RECEIVED. Hash: {}", transactionId, cryptoTransactionHash);

        // Lógica para el envío de fiat: Debería ser disparada por un event listener o job
        logger.info("Disparando procesamiento de pago fiat para transacción {}", transactionId);
        // Ej: EventPublisher.publish(new FiatPaymentRequestedEvent(transactionId));
        return updatedTransaction;
    }


    // --- Métodos de Finalización de Transacción ---

    @Transactional
    public Transaction completeTransaction(Long transactionId) {
        logger.info("Intentando completar transacción con ID: {}", transactionId);
        Transaction transaction = transactionRepository.findById(transactionId)
                .orElseThrow(() -> new ResourceNotFoundException("Transacción no encontrada con ID: " + transactionId));

        // Un ejemplo más estricto para completar:
        // Una transacción de compra (BUY) se completa cuando FIAT_RECEIVED y se confirma el envío de CRIPTO.
        // Una transacción de venta (SELL) se completa cuando CRYPTO_RECEIVED y se confirma el envío de FIAT.
        boolean canComplete = false;
        if (transaction.getType() == TransactionType.BUY && transaction.getStatus() == TransactionStatus.PENDING_CONFIRMATION) { // Asumiendo que PENDING_CONFIRMATION es el estado post-envío cripto
            canComplete = true;
        } else if (transaction.getType() == TransactionType.SELL && transaction.getStatus() == TransactionStatus.CRYPTO_RECEIVED) { // Asumiendo que CRYPTO_RECEIVED es el estado pre-envío fiat final
            // Aquí deberías tener un estado como FIAT_SENT o similar para ser estrictos
            // Por simplicidad, si CRYPTO_RECEIVED ya indica que el fiat está listo para enviarse o ya se envió y estamos esperando confirmación
            canComplete = true;
        } else if (transaction.getStatus() == TransactionStatus.FIAT_RECEIVED) { // Para casos generales si solo se requiere que una parte haya cumplido
            canComplete = true;
        }


        if (canComplete) {
            transaction.setStatus(TransactionStatus.COMPLETED);
            transaction.setCompletedAt(LocalDateTime.now());
            transaction.setUpdatedAt(LocalDateTime.now());
            Transaction completedTransaction = transactionRepository.save(transaction);
            logger.info("Transacción {} completada. Tipo: {}", transactionId, transaction.getType());
            return completedTransaction;
        } else {
            logger.warn("Intento de completar transacción {} en estado no permitido: {}. Tipo: {}", transactionId, transaction.getStatus(), transaction.getType());
            throw new InvalidTransactionStateException("La transacción no puede ser completada en su estado actual: " + transaction.getStatus());
        }
    }


    @Transactional
    public Transaction cancelTransaction(Long transactionId) {
        logger.info("Intentando cancelar transacción con ID: {}", transactionId);
        Transaction transaction = transactionRepository.findById(transactionId)
                .orElseThrow(() -> new ResourceNotFoundException("Transacción no encontrada con ID: " + transactionId));

        // Solo permitir cancelación si está en estados iniciales o pendientes y no se ha procesado ya una parte irreversible
        if (transaction.getStatus() == TransactionStatus.PENDING_CRYPTO_DEPOSIT ||
                transaction.getStatus() == TransactionStatus.PENDING_FIAT_PAYMENT ||
                transaction.getStatus() == TransactionStatus.INITIATED // Si tienes un estado INITIATED
        ) {
            transaction.setStatus(TransactionStatus.CANCELLED);
            transaction.setUpdatedAt(LocalDateTime.now());
            Transaction cancelledTransaction = transactionRepository.save(transaction);
            logger.info("Transacción {} cancelada. Estado anterior: {}", transactionId, cancelledTransaction.getStatus());
            return cancelledTransaction;
        } else {
            logger.warn("Intento de cancelar transacción {} en estado no permitido: {}", transactionId, transaction.getStatus());
            throw new InvalidTransactionStateException("La transacción no puede ser cancelada en su estado actual: " + transaction.getStatus());
        }
    }


    // --- Métodos de Consulta ---

    public Optional<Transaction> getTransactionById(Long transactionId) {
        logger.debug("Obteniendo transacción por ID: {}", transactionId);
        return transactionRepository.findById(transactionId);
    }

    public Page<Transaction> getUserTransactionHistory(Long userId, Pageable pageable) {
        logger.debug("Obteniendo historial de transacciones para usuario ID: {}", userId);
        User user = userService.findUserById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("Usuario no encontrado con ID: " + userId));
        return transactionRepository.findByUserOrderByCreatedAtDesc(user, pageable);
    }


    // --- Lógica de Interacción con Blockchain (MOCK UP y Asincronismo) ---
    // Estos métodos deberían ser llamados por un Worker o Event Listener,
    // ya que implican operaciones de red asíncronas y con posible reintento.

    /**
     * Procesa el envío de cripto al usuario para una transacción.
     * Este método debería ser llamado por un mecanismo de colas o un job.
     */
    @Transactional
    public void processCryptoSend(Long transactionId, String recipientAddress) { // Añadido recipientAddress para mayor claridad
        logger.info("Iniciando procesamiento de envío de cripto para transacción {} a dirección: {}", transactionId, recipientAddress);
        Transaction transaction = transactionRepository.findById(transactionId)
                .orElseThrow(() -> new ResourceNotFoundException("Transacción no encontrada para procesamiento de envío cripto: " + transactionId));

        // Asegúrate de que el estado es correcto para enviar cripto
        if (transaction.getStatus() != TransactionStatus.FIAT_RECEIVED &&
                transaction.getStatus() != TransactionStatus.PENDING_CUSTODIAL_SEND) { // Permite reintentar
            logger.warn("No se puede procesar envío de cripto para transacción {} en estado: {}", transactionId, transaction.getStatus());
            throw new InvalidTransactionStateException("No se puede enviar cripto, el fiat no ha sido recibido o el estado no es el correcto para la transacción " + transactionId);
        }

        // Actualiza el estado a un estado intermedio para evitar re-procesamientos y reflejar que el envío ha iniciado
        transaction.setStatus(TransactionStatus.PENDING_CUSTODIAL_SEND); // Nuevo estado si tu enum lo tiene
        transaction.setUpdatedAt(LocalDateTime.now());
        transactionRepository.save(transaction); // Guarda el cambio de estado antes de la llamada externa

        Mono<String> txHashMono;
        // Simulación: Aquí deberías obtener la transacción firmada del servicio de custodia/HSM.
        String signedTxHex = "0x" + UUID.randomUUID().toString().replace("-", "") + "MOCKTX"; // SIMULACIÓN.

        if (transaction.getBlockchain() == Blockchain.ETHEREUM || transaction.getBlockchain() == Blockchain.BINANCE_SMART_CHAIN) {
            txHashMono = blockchainEvmApiService.broadcastSignedTransaction(signedTxHex, transaction.getBlockchain());
        } else if (transaction.getBlockchain() == Blockchain.TRON) {
            logger.error("Lógica de envío de Tron no implementada en BlockchainEvmApiService.");
            // Si tuvieras un TronApiService separado, lo usarías aquí:
            // txHashMono = tronApiService.broadcastSignedTransaction(signedTxHex);
            throw new UnsupportedOperationException("Lógica de envío de Tron no implementada.");
        } else {
            logger.error("Blockchain no soportada para envío de cripto: {}", transaction.getBlockchain());
            throw new UnsupportedOperationException("Blockchain no soportada para envío de cripto: " + transaction.getBlockchain());
        }

        txHashMono.subscribe(
                txHash -> {
                    logger.info("Transacción asíncrona de cripto enviada. Hash: {}", txHash);
                    this.updateTransactionStatusAfterCryptoSend(transaction.getId(), txHash);
                },
                error -> {
                    logger.error("Error al enviar transacción de cripto para {}: {}", transaction.getId(), error.getMessage(), error);
                    this.updateTransactionStatusFailedCryptoSend(transaction.getId(), error.getMessage());
                }
        );
    }

    @Transactional
    public void updateTransactionStatusAfterCryptoSend(Long transactionId, String txHash) {
        logger.debug("Actualizando transacción {} a PENDING_CONFIRMATION con hash {}", transactionId, txHash);
        Transaction transaction = transactionRepository.findById(transactionId)
                .orElseThrow(() -> new ResourceNotFoundException("Transacción no encontrada para actualización post-envío: " + transactionId));
        transaction.setCryptoTransactionHash(txHash);
        // Podrías tener un estado PENDING_CONFIRMATION_ON_BLOCKCHAIN
        transaction.setStatus(TransactionStatus.PENDING_CONFIRMATION);
        transaction.setUpdatedAt(LocalDateTime.now());
        transactionRepository.save(transaction);
        logger.info("Estado de transacción {} actualizado a PENDING_CONFIRMATION con hash {}.", transactionId, txHash);
    }

    @Transactional
    public void updateTransactionStatusFailedCryptoSend(Long transactionId, String errorMessage) {
        logger.error("Actualizando transacción {} a FAILED debido a error en envío de cripto. Error: {}", transactionId, errorMessage);
        Transaction transaction = transactionRepository.findById(transactionId)
                .orElseThrow(() -> new ResourceNotFoundException("Transacción no encontrada para actualización de fallo post-envío: " + transactionId));
        transaction.setStatus(TransactionStatus.FAILED);
        // Asegúrate de que tu entidad Transaction tiene un campo 'errorMessage' y 'failureReason'
        // transaction.setErrorMessage("Envío de cripto fallido: " + errorMessage);
        transaction.setUpdatedAt(LocalDateTime.now());
        transactionRepository.save(transaction);
        logger.info("Estado de transacción {} actualizado a FAILED. Error: {}", transactionId, errorMessage);
    }

    /**
     * Procesa el pago fiat al usuario para una transacción de venta.
     * Este método debería ser llamado por un mecanismo de colas o un job.
     */
    @Transactional
    public void processFiatPayment(Long transactionId) {
        logger.info("Iniciando procesamiento de pago fiat para transacción {}", transactionId);
        Transaction transaction = transactionRepository.findById(transactionId)
                .orElseThrow(() -> new ResourceNotFoundException("Transacción no encontrada para procesamiento de pago fiat: " + transactionId));

        if (transaction.getStatus() != TransactionStatus.CRYPTO_RECEIVED &&
                transaction.getStatus() != TransactionStatus.PENDING_FIAT_PAYMENT_SEND) { // Permite reintentar
            logger.warn("No se puede procesar pago fiat para transacción {} en estado: {}", transactionId, transaction.getStatus());
            throw new InvalidTransactionStateException("No se puede enviar fiat, el cripto no ha sido recibido o el estado no es el correcto para la transacción " + transactionId);
        }

        // Actualiza el estado a un estado intermedio para reflejar que el pago fiat ha iniciado
        transaction.setStatus(TransactionStatus.PENDING_FIAT_PAYMENT_SEND); // Nuevo estado si tu enum lo tiene
        transaction.setUpdatedAt(LocalDateTime.now());
        transactionRepository.save(transaction); // Guarda el cambio de estado antes de la llamada externa

        String paymentReference = "PAY_REF_" + UUID.randomUUID().toString().substring(0, 8).toUpperCase(); // SIMULACIÓN de referencia de pago fiat

        try {
            // Llama a tu API de pago fiat. Esto debería ser asíncrono y con manejo de reintentos.
            // paymentGatewayService.processPayment(transaction.getUser().getBankAccount(), transaction.getFiatAmount());

            logger.info("Pago fiat para transacción {} simulado. Referencia: {}", transactionId, paymentReference);
            this.updateTransactionStatusAfterFiatPayment(transaction.getId(), paymentReference);

        } catch (Exception e) {
            logger.error("Error al procesar pago fiat para {}: {}", transactionId, e.getMessage(), e);
            this.updateTransactionStatusFailedFiatPayment(transaction.getId(), e.getMessage());
        }
    }

    @Transactional
    public void updateTransactionStatusAfterFiatPayment(Long transactionId, String paymentReference) {
        logger.debug("Actualizando transacción {} a COMPLETED con referencia de pago fiat {}", transactionId, paymentReference);
        Transaction transaction = transactionRepository.findById(transactionId)
                .orElseThrow(() -> new ResourceNotFoundException("Transacción no encontrada para actualización post-pago fiat: " + transactionId));
        transaction.setFiatPaymentReference(paymentReference);
        transaction.setStatus(TransactionStatus.COMPLETED); // Asumiendo que el pago fiat es el paso final para una venta
        transaction.setCompletedAt(LocalDateTime.now());
        transaction.setUpdatedAt(LocalDateTime.now());
        transactionRepository.save(transaction);
        logger.info("Estado de transacción {} actualizado a COMPLETED con referencia de pago fiat {}.", transactionId, paymentReference);
    }

    @Transactional
    public void updateTransactionStatusFailedFiatPayment(Long transactionId, String errorMessage) {
        logger.error("Actualizando transacción {} a FAILED debido a error en pago fiat. Error: {}", transactionId, errorMessage);
        Transaction transaction = transactionRepository.findById(transactionId)
                .orElseThrow(() -> new ResourceNotFoundException("Transacción no encontrada para actualización de fallo post-pago fiat: " + transactionId));
        transaction.setStatus(TransactionStatus.FAILED);
        // transaction.setErrorMessage("Pago fiat fallido: " + errorMessage);
        transaction.setUpdatedAt(LocalDateTime.now());
        transactionRepository.save(transaction);
        logger.info("Estado de transacción {} actualizado a FAILED. Error: {}", transactionId, errorMessage);
    }
}
