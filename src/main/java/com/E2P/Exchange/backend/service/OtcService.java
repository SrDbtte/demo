package com.E2P.Exchange.backend.service;

import com.E2P.Exchange.backend.model.*;
import com.E2P.Exchange.backend.repository.OtcDealRepository;
import com.E2P.Exchange.backend.repository.TransactionRepository;
import com.E2P.Exchange.backend.exception.ResourceNotFoundException; // Asume que creas esta
import com.E2P.Exchange.backend.exception.InvalidOtcDealStateException; // Asume que creas esta

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j; // Para logging
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.Optional;


@Service
@RequiredArgsConstructor // Usar Lombok para constructor, elimina el constructor explícito
@Slf4j // Habilita el logger
public class OtcService {

    private final OtcDealRepository otcDealRepository;
    private final TransactionRepository transactionRepository;
    private final UserService userService;

    @Transactional
    public OtcDeal createOtcDeal(Long initiatorUserId, TransactionType type, CryptoCurrency cryptoCurrency,
                                 Blockchain blockchain, // <--- ¡Añadido el parámetro blockchain!
                                 BigDecimal cryptoAmount, BigDecimal fiatAmount, BigDecimal agreedExchangeRate, LocalDateTime expiryTime) {
        log.info("Attempting to create OTC deal for user ID: {}", initiatorUserId);

        User initiatorUser = userService.findUserById(initiatorUserId)
                .orElseThrow(() -> new ResourceNotFoundException("Usuario iniciador no encontrado con ID: " + initiatorUserId));

        // Validaciones de elegibilidad del usuario
        if (!initiatorUser.isKycVerified()) {
            log.warn("User {} cannot create OTC deal: KYC not verified.", initiatorUserId);
            throw new InvalidOtcDealStateException("El usuario debe completar la verificación KYC para crear acuerdos OTC.");
        }
        if (initiatorUser.getStatus() != UserStatus.VERIFIED) {
            log.warn("User {} cannot create OTC deal: Invalid status {}.", initiatorUserId, initiatorUser.getStatus());
            throw new InvalidOtcDealStateException("El estado del usuario no permite crear acuerdos OTC. Estado actual: " + initiatorUser.getStatus());
        }

        // Validar si ya existe un OTC para la misma combinación pendiente (opcional, depende de la UX)
        // Optional<OtcDeal> existingPendingDeal = otcDealRepository.findByInitiatorUserAndStatusAndCryptoCurrencyAndBlockchain(
        //         initiatorUser, OtcDealStatus.PENDING_ACCEPTANCE, cryptoCurrency, blockchain
        // );
        // if (existingPendingDeal.isPresent()) {
        //     throw new IllegalStateException("Ya existe un acuerdo OTC pendiente para esta combinación de usuario/moneda/blockchain.");
        // }

        // Validaciones de montos y tasa
        if (cryptoAmount.compareTo(BigDecimal.ZERO) <= 0 || fiatAmount.compareTo(BigDecimal.ZERO) <= 0 || agreedExchangeRate.compareTo(BigDecimal.ZERO) <= 0) {
            throw new IllegalArgumentException("Los montos y la tasa de cambio deben ser positivos.");
        }
        if (expiryTime.isBefore(LocalDateTime.now().plusMinutes(5))) { // Ejemplo: mínimo 5 minutos de validez
            throw new IllegalArgumentException("El tiempo de expiración debe ser en el futuro y dar suficiente margen.");
        }


        OtcDeal otcDeal = OtcDeal.builder() // Usar builder si lo tienes en OtcDeal
                .initiatorUser(initiatorUser)
                .type(type)
                .cryptoCurrency(cryptoCurrency)
                .blockchain(blockchain) // <--- ¡Asignado aquí!
                .cryptoAmount(cryptoAmount)
                .fiatAmount(fiatAmount)
                .agreedExchangeRate(agreedExchangeRate)
                .status(OtcDealStatus.PENDING_ACCEPTANCE)
                .proposalTime(LocalDateTime.now())
                .expiryTime(expiryTime)
                .build();

        OtcDeal savedDeal = otcDealRepository.save(otcDeal);
        log.info("OTC deal created successfully with ID: {}", savedDeal.getId());
        return savedDeal;
    }


    @Transactional
    public OtcDeal acceptOtcDeal(Long otcDealId, Long acceptorUserId) { // Añadido acceptorUserId para futuras validaciones
        log.info("Attempting to accept OTC deal with ID: {} by user ID: {}", otcDealId, acceptorUserId);

        OtcDeal otcDeal = otcDealRepository.findById(otcDealId)
                .orElseThrow(() -> new ResourceNotFoundException("Acuerdo OTC no encontrado con ID: " + otcDealId));

        // Validar que el usuario aceptante no sea el mismo que el iniciador (crucial para OTC)
        if (otcDeal.getInitiatorUser().getId().equals(acceptorUserId)) {
            throw new IllegalArgumentException("Un usuario no puede aceptar su propio acuerdo OTC.");
        }

        // Validar el estado actual y la expiración
        if (otcDeal.getStatus() != OtcDealStatus.PENDING_ACCEPTANCE) {
            log.warn("OTC deal ID {} cannot be accepted. Current status: {}", otcDealId, otcDeal.getStatus());
            throw new InvalidOtcDealStateException("El acuerdo OTC no puede ser aceptado en su estado actual: " + otcDeal.getStatus());
        }
        if (otcDeal.getExpiryTime().isBefore(LocalDateTime.now())) {
            log.warn("OTC deal ID {} has expired.", otcDealId);
            // Si el acuerdo ha expirado, lo marcamos como EXPIRED antes de lanzar la excepción
            otcDeal.setStatus(OtcDealStatus.EXPIRED);
            otcDealRepository.save(otcDeal);
            throw new InvalidOtcDealStateException("El acuerdo OTC ha expirado.");
        }

        // Aquí podrías validar al acceptorUser (KYC, estado, etc.) si es necesario.
        // User acceptorUser = userService.findUserById(acceptorUserId)
        //         .orElseThrow(() -> new ResourceNotFoundException("Usuario aceptante no encontrado con ID: " + acceptorUserId));
        // if (!acceptorUser.isKycVerified() || acceptorUser.getStatus() != UserStatus.VERIFIED) {
        //     throw new InvalidOtcDealStateException("El usuario aceptante no es elegible.");
        // }

        otcDeal.setStatus(OtcDealStatus.ACCEPTED);
        otcDeal.setAcceptanceTime(LocalDateTime.now());
        // otcDeal.setAcceptorUser(acceptorUser); // Si añades un campo acceptorUser en OtcDeal
        OtcDeal updatedDeal = otcDealRepository.save(otcDeal);

        log.info("OTC deal ID {} accepted successfully.", otcDealId);
        return updatedDeal;
    }


    @Transactional
    public OtcDeal rejectOtcDeal(Long otcDealId) {
        log.info("Attempting to reject OTC deal with ID: {}", otcDealId);
        OtcDeal otcDeal = otcDealRepository.findById(otcDealId)
                .orElseThrow(() -> new ResourceNotFoundException("Acuerdo OTC no encontrado con ID: " + otcDealId));

        if (otcDeal.getStatus() != OtcDealStatus.PENDING_ACCEPTANCE) {
            log.warn("OTC deal ID {} cannot be rejected. Current status: {}", otcDealId, otcDeal.getStatus());
            throw new InvalidOtcDealStateException("El acuerdo OTC no puede ser rechazado en su estado actual: " + otcDeal.getStatus());
        }

        otcDeal.setStatus(OtcDealStatus.REJECTED);
        OtcDeal rejectedDeal = otcDealRepository.save(otcDeal);
        log.info("OTC deal ID {} rejected successfully.", otcDealId);
        return rejectedDeal;
    }

    @Transactional
    public OtcDeal expireOtcDeal(Long otcDealId) {
        log.info("Attempting to expire OTC deal with ID: {}", otcDealId);
        OtcDeal otcDeal = otcDealRepository.findById(otcDealId)
                .orElseThrow(() -> new ResourceNotFoundException("Acuerdo OTC no encontrado con ID: " + otcDealId));

        // Solo expira si está pendiente de aceptación y ya ha pasado la hora de expiración
        if (otcDeal.getStatus() == OtcDealStatus.PENDING_ACCEPTANCE && otcDeal.getExpiryTime().isBefore(LocalDateTime.now())) {
            otcDeal.setStatus(OtcDealStatus.EXPIRED);
            OtcDeal expiredDeal = otcDealRepository.save(otcDeal);
            log.info("OTC deal ID {} marked as EXPIRED.", otcDealId);
            return expiredDeal;
        }
        log.debug("OTC deal ID {} not eligible for expiration (status: {}, expiry: {}).", otcDealId, otcDeal.getStatus(), otcDeal.getExpiryTime());
        return otcDeal; // Si no está en estado pendiente o no ha expirado, no hace nada
    }


    @Transactional
    public Transaction createTransactionFromAcceptedOtcDeal(Long otcDealId) {
        log.info("Attempting to create transaction from accepted OTC deal with ID: {}", otcDealId);
        OtcDeal otcDeal = otcDealRepository.findById(otcDealId)
                .orElseThrow(() -> new ResourceNotFoundException("Acuerdo OTC no encontrado con ID: " + otcDealId));

        if (otcDeal.getStatus() != OtcDealStatus.ACCEPTED) {
            log.warn("Transaction cannot be created for OTC deal ID {} with status: {}. Must be ACCEPTED.", otcDealId, otcDeal.getStatus());
            throw new InvalidOtcDealStateException("Solo se puede crear una transacción de un acuerdo OTC ACEPTADO.");
        }

        // Previene la creación de múltiples transacciones para el mismo OTC deal si ya se inició una
        // Esto depende de cómo manejes la relación en OtcDeal y Transaction
        if (otcDeal.getStatus() == OtcDealStatus.TRANSACTION_INITIATED || otcDeal.getStatus() == OtcDealStatus.COMPLETED) {
            throw new IllegalStateException("La transacción ya ha sido iniciada o completada para este acuerdo OTC.");
        }


        Transaction transaction = Transaction.builder() // Usar builder si lo tienes en Transaction
                .user(otcDeal.getInitiatorUser()) // El usuario que inició el OTC
                .type(otcDeal.getType() == TransactionType.BUY ? TransactionType.OTC_BUY : TransactionType.OTC_SELL)
                .cryptoCurrency(otcDeal.getCryptoCurrency())
                .blockchain(otcDeal.getBlockchain()) // <--- ¡Usar la blockchain del OtcDeal!
                .cryptoAmount(otcDeal.getCryptoAmount())
                .fiatAmount(otcDeal.getFiatAmount())
                .exchangeRate(otcDeal.getAgreedExchangeRate())
                .otcDeal(otcDeal) // Vincula la transacción al acuerdo OTC
                .build();


        // Determina el estado inicial de la transacción en función del tipo OTC
        if (transaction.getType() == TransactionType.OTC_BUY) {
            transaction.setStatus(TransactionStatus.PENDING_FIAT_PAYMENT);
        } else { // OTC_SELL
            transaction.setStatus(TransactionStatus.PENDING_CRYPTO_DEPOSIT);
        }

        // Actualizar el estado del OtcDeal para indicar que la transacción ha sido iniciada
        otcDeal.setStatus(OtcDealStatus.TRANSACTION_INITIATED); // <--- Nuevo estado sugerido
        otcDealRepository.save(otcDeal); // Guarda el cambio de estado del OTC Deal

        Transaction savedTransaction = transactionRepository.save(transaction);
        log.info("Transaction created successfully for OTC deal ID {}. Transaction ID: {}", otcDealId, savedTransaction.getId());
        return savedTransaction;
    }


    public Page<OtcDeal> getUserOtcDeals(Long userId, Pageable pageable) {
        log.debug("Fetching OTC deals for user ID: {}", userId);
        User user = userService.findUserById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("Usuario no encontrado con ID: " + userId));
        return otcDealRepository.findByInitiatorUserOrderByProposalTimeDesc(user, pageable);
    }


    public Optional<OtcDeal> getOtcDealById(Long otcDealId) {
        log.debug("Fetching OTC deal by ID: {}", otcDealId);
        return otcDealRepository.findById(otcDealId);
    }
}
