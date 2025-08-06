package com.E2P.Exchange.backend.config; // O un paquete 'init'

import com.E2P.Exchange.backend.service.UserService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.CommandLineRunner;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
@Slf4j
public class DataLoader implements CommandLineRunner {

    private final UserService userService;

    @Override
    public void run(String... args) throws Exception {
        log.info("Initializing default roles...");
        userService.createRoleIfNotFound("ROLE_USER");
        userService.createRoleIfNotFound("ROLE_ADMIN"); // Si también necesitas un rol de admin por defecto
        log.info("Default roles initialized.");
    }
}
