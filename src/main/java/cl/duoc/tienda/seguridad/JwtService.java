package cl.duoc.tienda.seguridad;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import java.nio.charset.StandardCharsets;
import java.security.SecureRandom;
import java.util.Date;
import javax.crypto.SecretKey;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.env.Environment;
import org.springframework.core.env.Profiles;
import org.springframework.stereotype.Service;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

@Service
public class JwtService {

    private static final String TIPO_ACCESS = "access";
    private static final String TIPO_REFRESH = "refresh";
    private static final Logger LOGGER = LoggerFactory.getLogger(JwtService.class);
    private final SecretKey key;
    private final long expiracionMs;
    private final long refreshExpiracionMs;

    public JwtService(@Value("${jwt.secret}") String secret,
                      @Value("${jwt.expiration:3600000}") long expiracionMs,
                      @Value("${jwt.refresh-expiration:604800000}") long refreshExpiracionMs,
                      Environment environment) {
        byte[] secretBytes;
        if (secret == null || secret.isBlank()) {
            if (!environment.acceptsProfiles(Profiles.of("local"))) {
                throw new IllegalStateException("JWT_SECRET debe configurarse con al menos 32 bytes.");
            }
            secretBytes = new byte[32];
            new SecureRandom().nextBytes(secretBytes);
            LOGGER.warn("JWT_SECRET no está configurado; se generó una clave temporal para el perfil local.");
        } else {
            secretBytes = secret.getBytes(StandardCharsets.UTF_8);
        }
        if (secretBytes.length < 32) {
            throw new IllegalStateException("JWT_SECRET debe tener al menos 32 bytes.");
        }
        this.key = Keys.hmacShaKeyFor(secretBytes);
        this.expiracionMs = expiracionMs;
        this.refreshExpiracionMs = refreshExpiracionMs;
    }

    public String generarToken(String email, String rol) {
        Date ahora = new Date();
        return Jwts.builder()
                .subject(email)
                .claim("rol", rol)
                .claim("tipo", TIPO_ACCESS)
                .issuedAt(ahora)
                .expiration(new Date(ahora.getTime() + expiracionMs))
                .signWith(key)
                .compact();
    }

    public String generarRefreshToken(String email) {
        Date ahora = new Date();
        return Jwts.builder()
                .subject(email)
                .claim("tipo", TIPO_REFRESH)
                .issuedAt(ahora)
                .expiration(new Date(ahora.getTime() + refreshExpiracionMs))
                .signWith(key)
                .compact();
    }

    public Claims extraerClaims(String token) {
        return Jwts.parser().verifyWith(key).build()
                .parseSignedClaims(token)
                .getPayload();
    }

    public String extraerEmail(String token) {
        return extraerClaims(token).getSubject();
    }

    public boolean esRefreshToken(Claims claims) {
        return TIPO_REFRESH.equals(claims.get("tipo", String.class));
    }
}
