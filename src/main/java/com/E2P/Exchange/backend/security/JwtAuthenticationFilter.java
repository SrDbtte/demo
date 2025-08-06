package com.E2P.Exchange.backend.security;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j; // Importar Slf4j para logging
import org.springframework.lang.NonNull;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.web.authentication.WebAuthenticationDetailsSource;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import io.jsonwebtoken.ExpiredJwtException; // Puedes importar excepciones específicas de JWT
import io.jsonwebtoken.MalformedJwtException;
import io.jsonwebtoken.security.SignatureException; // Necesitarás la importación de 'io.jsonwebtoken.security' para SignatureException


@Component
@RequiredArgsConstructor
@Slf4j // Habilitar logging
public class JwtAuthenticationFilter extends OncePerRequestFilter {

    private final JwtService jwtService;
    private final UserDetailsService userDetailsService;

    @Override
    protected void doFilterInternal(
            @NonNull HttpServletRequest request,
            @NonNull HttpServletResponse response,
            @NonNull FilterChain filterChain
    ) throws ServletException, IOException {
        final String authHeader = request.getHeader("Authorization");
        final String jwt;
        final String userEmail;

        // 1. Si no hay encabezado Authorization o no empieza con "Bearer ",
        //    simplemente continúa la cadena de filtros sin autenticar.
        if (authHeader == null || !authHeader.startsWith("Bearer ")) {
            filterChain.doFilter(request, response);
            return;
        }

        jwt = authHeader.substring(7); // Extrae el token JWT (después de "Bearer ")

        try {
            userEmail = jwtService.extractUsername(jwt); // Extrae el email del token

            // 2. Si se extrajo un email y no hay autenticación en el contexto de seguridad
            if (userEmail != null && SecurityContextHolder.getContext().getAuthentication() == null) {
                // Carga los detalles del usuario
                UserDetails userDetails = this.userDetailsService.loadUserByUsername(userEmail);

                // 3. Valida el token JWT
                if (jwtService.isTokenValid(jwt, userDetails)) {
                    // Si el token es válido, crea un token de autenticación de Spring Security
                    UsernamePasswordAuthenticationToken authToken = new UsernamePasswordAuthenticationToken(
                            userDetails,
                            null, // Las credenciales son nulas porque el token ya validó al usuario
                            userDetails.getAuthorities() // Asigna las autoridades/roles del usuario
                    );
                    authToken.setDetails(
                            new WebAuthenticationDetailsSource().buildDetails(request) // Añade detalles de la solicitud
                    );

                    // 4. Establece el token en el contexto de seguridad de Spring
                    SecurityContextHolder.getContext().setAuthentication(authToken);
                    log.debug("Usuario autenticado correctamente: {}", userEmail);
                } else {
                    log.warn("Token JWT inválido para el usuario: {}", userEmail);
                    // Opcional: Podrías enviar un error 401 aquí directamente,
                    // pero es mejor dejar que Spring Security lo maneje o un ExceptionHandlerFilter.
                }
            }
        } catch (ExpiredJwtException e) {
            log.warn("Token JWT expirado para la solicitud: {}", request.getRequestURI());
            response.setStatus(HttpServletResponse.SC_UNAUTHORIZED); // 401 Unauthorized
            response.getWriter().write("{\"error\":\"Token expirado\"}");
            return; // Detener la cadena de filtros aquí
        } catch (SignatureException | MalformedJwtException e) {
            log.warn("Token JWT inválido o corrupto para la solicitud: {}. Error: {}", request.getRequestURI(), e.getMessage());
            response.setStatus(HttpServletResponse.SC_UNAUTHORIZED); // 401 Unauthorized
            response.getWriter().write("{\"error\":\"Token inválido\"}");
            return; // Detener la cadena de filtros aquí
        } catch (Exception e) {
            log.error("Error inesperado en JwtAuthenticationFilter: {}", e.getMessage(), e);
            response.setStatus(HttpServletResponse.SC_INTERNAL_SERVER_ERROR); // 500 Internal Server Error
            response.getWriter().write("{\"error\":\"Error interno del servidor\"}");
            return; // Detener la cadena de filtros aquí
        }

        // Continúa con el siguiente filtro en la cadena
        filterChain.doFilter(request, response);
    }
}