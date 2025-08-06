package com.E2P.Exchange.backend.controller;

import com.E2P.Exchange.backend.exception.UserNotFoundException;
import com.E2P.Exchange.backend.model.OtcDeal;
import com.E2P.Exchange.backend.model.Transaction;
import com.E2P.Exchange.backend.service.OtcService;
import com.E2P.Exchange.backend.service.UserService;
import jakarta.validation.Valid;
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

@RestController
@RequestMapping("/api/v1/otc")
@RequiredArgsConstructor
@Slf4j
public class OtcDealController {

    private final OtcService otcService;
    private final UserService userService;

    // Asegúrate de que el record CreateOtcDealRequest esté definido correctamente (ver arriba)

    @PostMapping
    @PreAuthorize("hasAnyRole('USER', 'ADMIN')")
    public ResponseEntity<OtcDeal> createOtcDeal(
            @AuthenticationPrincipal UserDetails userDetails,
            @Valid @RequestBody CreateOtcDealRequest request) {
        log.info("Received request to create OTC deal for user: {}", userDetails.getUsername());

        Long userId = userService.findUserByEmail(userDetails.getUsername())
                .orElseThrow(() -> new UserNotFoundException("Usuario autenticado no encontrado o token inválido")).getId();

        OtcDeal newOtcDeal = otcService.createOtcDeal(
                userId,
                request.type(),
                request.cryptoCurrency(),
                request.blockchain(), // <--- ¡CORRECCIÓN AQUÍ! Pasa el campo blockchain
                request.cryptoAmount(),
                request.fiatAmount(),
                request.agreedExchangeRate(),
                request.expiryTime()
        );
        log.info("OTC deal created successfully with ID: {} for user: {}", newOtcDeal.getId(), userDetails.getUsername());
        return ResponseEntity.status(HttpStatus.CREATED).body(newOtcDeal);
    }

    @PutMapping("/{id}/accept")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<OtcDeal> acceptOtcDeal(
            @PathVariable Long id,
            @AuthenticationPrincipal UserDetails userDetails // Necesitas el usuario que acepta
    ) {
        log.info("Admin received request to accept OTC deal with ID: {}", id);

        // Obtener el ID del usuario ADMIN que está aceptando
        Long adminId = userService.findUserByEmail(userDetails.getUsername())
                .orElseThrow(() -> new UserNotFoundException("Usuario administrador no encontrado o token inválido")).getId();

        OtcDeal acceptedDeal = otcService.acceptOtcDeal(id, adminId); // <--- ¡CORRECCIÓN AQUÍ! Pasa el adminId
        log.info("OTC deal with ID: {} accepted by admin (user ID: {}).", id, adminId);
        return ResponseEntity.ok(acceptedDeal);
    }

    @PutMapping("/{id}/reject")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<OtcDeal> rejectOtcDeal(@PathVariable Long id) {
        log.info("Admin received request to reject OTC deal with ID: {}", id);
        OtcDeal rejectedDeal = otcService.rejectOtcDeal(id);
        log.info("OTC deal with ID: {} rejected by admin.", id);
        return ResponseEntity.ok(rejectedDeal);
    }

    @PostMapping("/{id}/create-transaction")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<Transaction> createTransactionFromAcceptedOtcDeal(@PathVariable Long id) {
        log.info("Admin received request to create transaction from accepted OTC deal with ID: {}", id);
        Transaction transaction = otcService.createTransactionFromAcceptedOtcDeal(id);
        log.info("Transaction created successfully from OTC deal ID: {} with transaction ID: {}", id, transaction.getId());
        return ResponseEntity.status(HttpStatus.CREATED).body(transaction);
    }

    @GetMapping("/{id}")
    @PreAuthorize("hasAnyRole('USER', 'ADMIN')")
    public ResponseEntity<OtcDeal> getOtcDealById(@PathVariable Long id, @AuthenticationPrincipal UserDetails userDetails) {
        log.info("Received request to get OTC deal by ID: {} for user: {}", id, userDetails.getUsername());

        Long userId = userService.findUserByEmail(userDetails.getUsername())
                .orElseThrow(() -> new UserNotFoundException("Usuario autenticado no encontrado o token inválido")).getId();

        return otcService.getOtcDealById(id)
                .filter(deal -> deal.getInitiatorUser().getId().equals(userId) || userDetails.getAuthorities().stream().anyMatch(a -> a.getAuthority().equals("ROLE_ADMIN")))
                .map(ResponseEntity::ok)
                .orElseGet(() -> {
                    log.warn("OTC deal with ID {} not found or does not belong to user {}", id, userDetails.getUsername());
                    return ResponseEntity.notFound().build();
                });
    }

    @GetMapping("/my-deals")
    @PreAuthorize("hasAnyRole('USER', 'ADMIN')")
    public ResponseEntity<Page<OtcDeal>> getMyOtcDeals(
            @AuthenticationPrincipal UserDetails userDetails,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size) {
        log.info("Received request to get paginated OTC deals for user: {} (Page: {}, Size: {})", userDetails.getUsername(), page, size);

        Long userId = userService.findUserByEmail(userDetails.getUsername())
                .orElseThrow(() -> new UserNotFoundException("Usuario autenticado no encontrado o token inválido")).getId();

        Pageable pageable = PageRequest.of(page, size);
        Page<OtcDeal> deals = otcService.getUserOtcDeals(userId, pageable);
        log.info("Found {} OTC deals for user: {} on page {} of {}", deals.getNumberOfElements(), userDetails.getUsername(), deals.getNumber() + 1, deals.getTotalPages());
        return ResponseEntity.ok(deals);
    }
}