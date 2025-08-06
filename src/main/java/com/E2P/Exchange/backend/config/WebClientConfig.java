package com.E2P.Exchange.backend.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.reactive.function.client.WebClient; // <-- IMPORTANTE: Añadir esta importación
import org.springframework.http.HttpHeaders; // <-- IMPORTANTE: Añadir esta importación
import org.springframework.http.MediaType; // <-- IMPORTANTE: Añadir esta importación

@Configuration
public class WebClientConfig {

    // Mantén solo esta definición de bean de WebClient.
    // Es más flexible ya que permite configurar una URL base y encabezados por defecto.
    @Bean
    public WebClient webClient(WebClient.Builder builder) {
        // NOTA: Reemplaza "http://your-blockchain-api-url.com" con la URL base real
        // de tu API de blockchain si tienes una que se aplica a todas las llamadas.
        // Si las URLs son muy diferentes para cada blockchain, puedes dejar .baseUrl("")
        // y construir la URL completa en tu servicio.
        return builder
                .baseUrl("http://your-blockchain-api-url.com") // O déjalo vacío si las URLs varían mucho
                .defaultHeader(HttpHeaders.CONTENT_TYPE, MediaType.APPLICATION_JSON_VALUE)
                .build();
    }

    // ELIMINA la otra definición de webClient() que no toma argumentos,
    // ya que causaría un conflicto de beans.
}