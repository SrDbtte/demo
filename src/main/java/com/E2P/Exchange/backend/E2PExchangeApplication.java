package com.E2P.Exchange.backend; // Este es el paquete principal de tu aplicación

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.autoconfigure.domain.EntityScan; // Opcional pero recomendado si tus entidades no están en el mismo paquete o subpaquetes
import org.springframework.context.annotation.ComponentScan; // Opcional pero recomendado si tus componentes no están en el mismo paquete o subpaquetes
import org.springframework.data.jpa.repository.config.EnableJpaRepositories; // Opcional pero recomendado si tus repositorios no están en el mismo paquete o subpaquetes

@SpringBootApplication // Esta anotación marca la clase como la configuración principal de Spring Boot
@ComponentScan(basePackages = {"com.E2P.Exchange.backend.*"}) // Escanea todos los componentes de tu backend
@EntityScan(basePackages = {"com.E2P.Exchange.backend.model"}) // Escanea tus entidades JPA
@EnableJpaRepositories(basePackages = {"com.E2P.Exchange.backend.repository"}) // Escanea tus repositorios JPA
public class E2PExchangeApplication {

    public static void main(String[] args) {
        // Este es el método principal que arranca tu aplicación Spring Boot
        SpringApplication.run(E2PExchangeApplication.class, args);
        System.out.println("¡Aplicación E2P Exchange Backend iniciada correctamente!");
    }

}