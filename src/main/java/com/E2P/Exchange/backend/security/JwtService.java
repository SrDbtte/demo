package com.E2P.Exchange.backend.security;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.JwtException;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.SignatureAlgorithm;
import io.jsonwebtoken.io.Decoders;
import io.jsonwebtoken.security.Keys;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.stereotype.Service;

import javax.crypto.SecretKey;
import java.util.Date;
import java.util.HashMap;
import java.util.Map;
import java.util.function.Function;

@Service
public class JwtService {

    // Si estás usando el logger, asegúrate de que esté declarado.
    // private static final Logger log = LoggerFactory.getLogger(JwtService.class);

    @Value("${application.security.jwt.secret-key}")
    private String secretKey;
    @Value("${application.security.jwt.expiration}")
    private long jwtExpiration;


    public String extractUsername(String token) {
        return extractClaim(token, Claims::getSubject);
    }

    public <T> T extractClaim(String token, Function<Claims, T> claimsResolver) {
        final Claims claims = extractAllClaims(token);
        return claimsResolver.apply(claims);
    }

    public String generateToken(UserDetails userDetails) {
        return generateToken(new HashMap<>(), userDetails);
    }

    public String generateToken(
            Map<String, Object> extraClaims,
            UserDetails userDetails
    ) {
        return Jwts.builder()
                // -- CORRECCIÓN PARA JJWT 0.11.5 --
                // Antes: .claims(extraClaims)
                .setClaims(extraClaims) // Usar setClaims para la versión 0.11.5
                // -- FIN CORRECCIÓN --

                // -- Es buena práctica usar setSubject, setIssuedAt, setExpiration en 0.11.x --
                .setSubject(userDetails.getUsername())
                .setIssuedAt(new Date(System.currentTimeMillis()))
                .setExpiration(new Date(System.currentTimeMillis() + jwtExpiration))
                // -- FIN BUENAS PRÁCTICAS --

                // -- CORRECCIÓN PARA JJWT 0.11.5 --
                // Antes: .signWith(getSignInKey(), Jwts.SIG.HS256)
                .signWith(getSignInKey(), SignatureAlgorithm.HS256) // Usar SignatureAlgorithm.HS256 para 0.11.5
                // -- FIN CORRECCIÓN --
                .compact();
    }

    public boolean isTokenValid(String token, UserDetails userDetails) {
        try {
            final String username = extractUsername(token);
            return (username.equals(userDetails.getUsername())) && !isTokenExpired(token);
        } catch (JwtException e) {
            // Si usas el logger, descomenta la línea de abajo
            // log.warn("Token JWT inválido o expirado: {}", e.getMessage());
            return false;
        }
    }

    private boolean isTokenExpired(String token) {
        return extractExpiration(token).before(new Date());
    }

    private Date extractExpiration(String token) {
        return extractClaim(token, Claims::getExpiration);
    }

    // Nota: Este método lanzará JwtException si el token es inválido/expirado/corrupto
    private Claims extractAllClaims(String token) {
        return Jwts
                .parserBuilder() // Este método SÍ es compatible con 0.11.5
                .setSigningKey(getSignInKey())
                .build()
                .parseClaimsJws(token)
                .getBody();
    }

    private SecretKey getSignInKey() {
        byte[] keyBytes = Decoders.BASE64.decode(secretKey);
        return Keys.hmacShaKeyFor(keyBytes);
    }
}