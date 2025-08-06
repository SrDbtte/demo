package com.E2P.Exchange.backend.controller;

import com.E2P.Exchange.backend.exception.UserNotFoundException; // Importar la nueva excepción
import com.E2P.Exchange.backend.model.Blockchain;
import com.E2P.Exchange.backend.model.CryptoCurrency;
import com.E2P.Exchange.backend.model.CryptoWallet;
import com.E2P.Exchange.backend.service.CryptoWalletService;
import com.E2P.Exchange.backend.service.UserService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j; // Para logging
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.web.bind.annotation.*;

import java.util.List;
// Ya no se necesita HashMap y Map aquí si se usa ControllerAdvice para errores

@RestController
@RequestMapping("/api/v1/wallets")
@RequiredArgsConstructor
@Slf4j // Habilitar logging
public class CryptoWalletController {

    private final CryptoWalletService cryptoWalletService;
    private final UserService userService;

    // Opcional: DTO para la creación de billetera si se prefiere @RequestBody
    /*
    static class CreateWalletRequest {
        @NonNull private CryptoCurrency currency;
        @NonNull private Blockchain blockchain;
        // Getters, Setters, Constructor
    }
    */

    @PostMapping
    @PreAuthorize("hasAnyRole('USER', 'ADMIN')")
    public ResponseEntity<CryptoWallet> createWallet(
            @AuthenticationPrincipal UserDetails userDetails,
            @RequestParam CryptoCurrency currency, // O @RequestBody CreateWalletRequest request
            @RequestParam Blockchain blockchain) { // Si usas DTO, estos serían parte del DTO
        log.info("Received request to create wallet for user: {}", userDetails.getUsername());
        Long userId = userService.findUserByEmail(userDetails.getUsername())
                .orElseThrow(() -> new UserNotFoundException("Usuario autenticado no encontrado o token inválido")).getId();

        // El servicio debe lanzar excepciones específicas (ej. IllegalArgumentException, IllegalStateException, UnsupportedOperationException)
        // que serán capturadas por el GlobalExceptionHandler.
        CryptoWallet newWallet = cryptoWalletService.createWalletForUser(userId, currency, blockchain);
        log.info("Wallet created successfully for user {} with ID: {}", userDetails.getUsername(), newWallet.getId());
        return ResponseEntity.status(HttpStatus.CREATED).body(newWallet); // 201 Created para creación
    }

    @GetMapping
    @PreAuthorize("hasAnyRole('USER', 'ADMIN')")
    public ResponseEntity<List<CryptoWallet>> getUserWallets(@AuthenticationPrincipal UserDetails userDetails) {
        log.info("Received request to get wallets for user: {}", userDetails.getUsername());
        Long userId = userService.findUserByEmail(userDetails.getUsername())
                .orElseThrow(() -> new UserNotFoundException("Usuario autenticado no encontrado o token inválido")).getId();

        List<CryptoWallet> wallets = cryptoWalletService.getUserWallets(userId);
        if (wallets.isEmpty()) {
            log.info("No wallets found for user: {}", userDetails.getUsername());
            return ResponseEntity.noContent().build(); // 204 No Content si no hay billeteras
        }
        log.info("Found {} wallets for user: {}", wallets.size(), userDetails.getUsername());
        return ResponseEntity.ok(wallets);
    }

    @GetMapping("/{id}")
    @PreAuthorize("hasAnyRole('USER', 'ADMIN')")
    public ResponseEntity<CryptoWallet> getWalletById(@PathVariable Long id, @AuthenticationPrincipal UserDetails userDetails) {
        log.info("Received request to get wallet by ID: {} for user: {}", id, userDetails.getUsername());
        Long userId = userService.findUserByEmail(userDetails.getUsername())
                .orElseThrow(() -> new UserNotFoundException("Usuario autenticado no encontrado o token inválido")).getId();

        // Asegúrate de que getWalletById en el servicio también pueda lanzar una excepción
        // si la billetera no existe o no pertenece al usuario para que el ControllerAdvice la capture.
        return cryptoWalletService.getWalletById(id)
                .filter(wallet -> wallet.getUser().getId().equals(userId))
                .map(ResponseEntity::ok) // Uso de método de referencia
                .orElseGet(() -> { // Usar orElseGet para loggear si no se encuentra
                    log.warn("Wallet with ID {} not found or does not belong to user {}", id, userDetails.getUsername());
                    return ResponseEntity.notFound().build();
                });
    }

    // El método createErrorResponse se movería al GlobalExceptionHandler
    // private Map<String, String> createErrorResponse(String message, HttpStatus status) { ... }
}