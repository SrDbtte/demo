package com.E2P.Exchange.backend.controller;

import com.E2P.Exchange.backend.exception.UnsupportedTransactionTypeException;
import com.E2P.Exchange.backend.exception.UserNotFoundException;
import com.E2P.Exchange.backend.model.Transaction;
import com.E2P.Exchange.backend.service.TransactionService;
import com.E2P.Exchange.backend.service.UserService;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.web.bind.annotation.*;

import java.util.Optional;

@RestController
@RequestMapping("/api/v1/transactions")
@RequiredArgsConstructor
@Slf4j // Habilita el logger
public class TransactionController {

    private final TransactionService transactionService;
    private final UserService userService;

    @PostMapping("/initiate")
    @PreAuthorize("hasAnyRole('USER', 'ADMIN')")
    public ResponseEntity<Transaction> initiateTransaction(
            @AuthenticationPrincipal UserDetails userDetails,
            @Valid @RequestBody InitiateTransactionRequest request) { // Añadir @Valid
        log.info("Received request to initiate transaction for user: {}", userDetails.getUsername());

        Long userId = userService.findUserByEmail(userDetails.getUsername())
                .orElseThrow(() -> new UserNotFoundException("Usuario autenticado no encontrado o token inválido")).getId();

        Transaction newTransaction;
        // La lógica de negocio se delega al servicio.
        // El servicio debería manejar la validación del 'type' y lanzar una excepción si es inválido.
        if ("BUY".equalsIgnoreCase(request.type())) {
            newTransaction = transactionService.initiateBuyTransaction(
                    userId,
                    request.currency(),
                    request.blockchain(),
                    request.amount(), // Aquí es fiatAmount
                    request.exchangeRate()
            );
        } else if ("SELL".equalsIgnoreCase(request.type())) {
            newTransaction = transactionService.initiateSellTransaction(
                    userId,
                    request.currency(),
                    request.blockchain(),
                    request.amount(), // Aquí es cryptoAmount
                    request.exchangeRate()
            );
        } else {
            // Esto ya debería ser capturado por @Valid y @Pattern en el DTO,
            // pero como fallback si la validación del DTO no es suficiente o se omite.
            log.error("Invalid transaction type received: {}", request.type());
            throw new UnsupportedTransactionTypeException("Tipo de transacción no soportado: " + request.type());
        }

        log.info("Transaction initiated successfully with ID: {} for user: {}", newTransaction.getId(), userDetails.getUsername());
        return ResponseEntity.status(HttpStatus.CREATED).body(newTransaction); // 201 Created
    }

    @PutMapping("/{id}/fiat-received")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<Transaction> updateFiatPaymentReceived(@PathVariable Long id, @RequestParam @NotBlank(message = "Payment reference cannot be empty") String paymentReference) {
        log.info("Admin received request to confirm fiat payment for transaction ID: {}", id);
        // El servicio debe lanzar excepciones si el estado no es válido o la transacción no existe
        Transaction updatedTransaction = transactionService.updateTransactionFiatPaymentReceived(id, paymentReference);
        log.info("Fiat payment confirmed for transaction ID: {}.", id);
        return ResponseEntity.ok(updatedTransaction);
    }

    @PutMapping("/{id}/crypto-received")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<Transaction> updateCryptoReceived(@PathVariable Long id, @RequestParam @NotBlank(message = "Crypto transaction hash cannot be empty") String cryptoTransactionHash) {
        log.info("Admin received request to confirm crypto received for transaction ID: {}", id);
        // El servicio debe lanzar excepciones si el estado no es válido o la transacción no existe
        Transaction updatedTransaction = transactionService.updateTransactionCryptoReceived(id, cryptoTransactionHash);
        log.info("Crypto received confirmed for transaction ID: {}.", id);
        return ResponseEntity.ok(updatedTransaction);
    }

    @PutMapping("/{id}/complete")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<Transaction> completeTransaction(@PathVariable Long id) {
        log.info("Admin received request to complete transaction ID: {}", id);
        // El servicio debe lanzar excepciones si el estado no es válido o la transacción no existe
        Transaction completedTransaction = transactionService.completeTransaction(id);
        log.info("Transaction ID: {} completed.", id);
        return ResponseEntity.ok(completedTransaction);
    }

    @PutMapping("/{id}/cancel")
    @PreAuthorize("hasAnyRole('USER', 'ADMIN')")
    public ResponseEntity<Transaction> cancelTransaction(@PathVariable Long id, @AuthenticationPrincipal UserDetails userDetails) {
        log.info("Received request to cancel transaction ID: {} for user: {}", id, userDetails.getUsername());

        Long userId = userService.findUserByEmail(userDetails.getUsername())
                .orElseThrow(() -> new UserNotFoundException("Usuario autenticado no encontrado o token inválido")).getId();

        Optional<Transaction> transaction = transactionService.getTransactionById(id);

        // Se asegura de que la transacción exista y pertenezca al usuario, o que el usuario sea ADMIN.
        if (transaction.isEmpty() || (!transaction.get().getUser().getId().equals(userId) &&
                userDetails.getAuthorities().stream().noneMatch(a -> a.getAuthority().equals("ROLE_ADMIN")))) {
            log.warn("Attempt to cancel transaction ID: {} by unauthorized user {}. Transaction not found or not owned.", id, userDetails.getUsername());
            return ResponseEntity.notFound().build(); // 404 Not Found si no existe o no tiene permisos
        }

        // El servicio debe lanzar IllegalStateException si la transacción no puede ser cancelada
        Transaction cancelledTransaction = transactionService.cancelTransaction(id);
        log.info("Transaction ID: {} cancelled by user: {}.", id, userDetails.getUsername());
        return ResponseEntity.ok(cancelledTransaction);
    }

    @GetMapping("/{id}")
    @PreAuthorize("hasAnyRole('USER', 'ADMIN')")
    public ResponseEntity<Transaction> getTransactionById(@PathVariable Long id, @AuthenticationPrincipal UserDetails userDetails) {
        log.info("Received request to get transaction by ID: {} for user: {}", id, userDetails.getUsername());

        Long userId = userService.findUserByEmail(userDetails.getUsername())
                .orElseThrow(() -> new UserNotFoundException("Usuario autenticado no encontrado o token inválido")).getId();

        return transactionService.getTransactionById(id)
                .filter(t -> t.getUser().getId().equals(userId) || userDetails.getAuthorities().stream().anyMatch(a -> a.getAuthority().equals("ROLE_ADMIN")))
                .map(ResponseEntity::ok)
                .orElseGet(() -> {
                    log.warn("Transaction with ID {} not found or does not belong to user {}", id, userDetails.getUsername());
                    return ResponseEntity.notFound().build();
                });
    }

    @GetMapping("/history")
    @PreAuthorize("hasAnyRole('USER', 'ADMIN')")
    public ResponseEntity<Page<Transaction>> getUserTransactionHistory(
            @AuthenticationPrincipal UserDetails userDetails,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size) {
        log.info("Received request to get paginated transaction history for user: {} (Page: {}, Size: {})", userDetails.getUsername(), page, size);

        Long userId = userService.findUserByEmail(userDetails.getUsername())
                .orElseThrow(() -> new UserNotFoundException("Usuario autenticado no encontrado o token inválido")).getId();

        Pageable pageable = PageRequest.of(page, size);
        Page<Transaction> history = transactionService.getUserTransactionHistory(userId, pageable);
        log.info("Found {} transactions for user: {} on page {} of {}", history.getNumberOfElements(), userDetails.getUsername(), history.getNumber() + 1, history.getTotalPages());
        return ResponseEntity.ok(history);
    }
}