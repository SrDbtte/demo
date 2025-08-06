package com.E2P.Exchange.backend.controller;

import com.E2P.Exchange.backend.security.AuthenticationRequest;
import com.E2P.Exchange.backend.security.AuthenticationResponse;
import com.E2P.Exchange.backend.security.AuthenticationService;
import com.E2P.Exchange.backend.security.RegisterRequest;
import jakarta.validation.Valid; // Importación necesaria para @Valid
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j; // Para logging
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/auth")
@RequiredArgsConstructor
@Slf4j // Habilita el logger
public class AuthenticationController {

    private final AuthenticationService service;

    @PostMapping("/register")
    public ResponseEntity<AuthenticationResponse> register(
            @Valid @RequestBody RegisterRequest request // Añadir @Valid
    ) {
        log.info("Received registration request for email: {}", request.getEmail());
        // El AuthenticationService debería lanzar excepciones por email ya registrado
        // que serían capturadas por el @ControllerAdvice.
        return ResponseEntity.ok(service.register(request));
    }

    @PostMapping("/authenticate")
    public ResponseEntity<AuthenticationResponse> authenticate(
            @Valid @RequestBody AuthenticationRequest request // Añadir @Valid
    ) {
        log.info("Received authentication request for email: {}", request.getEmail());
        // El AuthenticationService debería lanzar excepciones por credenciales inválidas
        // que serían capturadas por el @ControllerAdvice.
        return ResponseEntity.ok(service.authenticate(request));
    }
}