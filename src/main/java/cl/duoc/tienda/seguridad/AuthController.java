package cl.duoc.tienda.seguridad;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.JwtException;
import java.util.Locale;
import java.util.Map;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.AuthenticationException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/auth")
public class AuthController {

    private final AuthenticationManager authManager;
    private final CuentaSeguridadRepository repo;
    private final PasswordEncoder encoder;
    private final JwtService jwtService;

    public AuthController(AuthenticationManager authManager, CuentaSeguridadRepository repo,
                          PasswordEncoder encoder, JwtService jwtService) {
        this.authManager = authManager;
        this.repo = repo;
        this.encoder = encoder;
        this.jwtService = jwtService;
    }

    public record Credenciales(String email, String password) {}
    public record RefreshRequest(String refreshToken) {}

    @GetMapping("/me")
    @PreAuthorize("isAuthenticated()")
    public ResponseEntity<Map<String, String>> sesionActual(Authentication authentication) {
        String rol = authentication.getAuthorities().stream()
                .map(GrantedAuthority::getAuthority)
                .filter(authority -> authority.startsWith("ROLE_"))
                .map(authority -> authority.substring("ROLE_".length()))
                .findFirst()
                .orElseThrow(() -> new AccessDeniedException("La cuenta no tiene un rol asignado."));
        return ResponseEntity.ok(Map.of(
                "email", authentication.getName(),
                "rol", rol
        ));
    }

    @PostMapping("/login")
    public ResponseEntity<?> login(@RequestBody Credenciales req) {
        if (req == null) {
            return ResponseEntity.badRequest()
                    .body(Map.of("message", "Ingresa un correo y una contraseña."));
        }
        String email = normalizarEmail(req.email());
        if (!emailValido(email) || req.password() == null || req.password().isBlank()) {
            return ResponseEntity.badRequest()
                    .body(Map.of("message", "Ingresa un correo válido y una contraseña."));
        }
        try {
            authManager.authenticate(
                    new UsernamePasswordAuthenticationToken(email, req.password()));
        } catch (AuthenticationException e) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                    .body(Map.of("message", "Correo o contraseña incorrectos."));
        }
        CuentaSeguridad cuenta = repo.findByEmailIgnoreCase(email).orElseThrow();
        return respuestaAutenticada(cuenta, HttpStatus.OK);
    }

    @PostMapping("/registro")
    public ResponseEntity<?> registro(@RequestBody Credenciales req) {
        if (req == null) {
            return ResponseEntity.badRequest()
                    .body(Map.of("message", "Ingresa un correo y una contraseña."));
        }
        String email = normalizarEmail(req.email());
        if (!emailValido(email) || req.password() == null || req.password().length() < 8) {
            return ResponseEntity.badRequest()
                    .body(Map.of("message",
                            "Ingresa un correo válido y una contraseña de al menos 8 caracteres."));
        }
        if (repo.existsByEmailIgnoreCase(email)) {
            return ResponseEntity.status(HttpStatus.CONFLICT)
                    .body(Map.of("message", "Ese correo ya está registrado."));
        }
        CuentaSeguridad cuenta = repo.saveAndFlush(
                new CuentaSeguridad(email, encoder.encode(req.password()), Rol.CLIENTE));
        return respuestaAutenticada(cuenta, HttpStatus.CREATED);
    }

    private ResponseEntity<Map<String, String>> respuestaAutenticada(
            CuentaSeguridad cuenta,
            HttpStatus status
    ) {
        return ResponseEntity.status(status).body(respuestaConTokens(cuenta));
    }

    private String normalizarEmail(String email) {
        return email == null ? "" : email.trim().toLowerCase(Locale.ROOT);
    }

    private boolean emailValido(String email) {
        return email.matches("^[^\\s@]+@[^\\s@]+\\.[^\\s@]+$");
    }

    @PostMapping("/refresh")
    public ResponseEntity<?> refresh(@RequestBody RefreshRequest req) {
        if (req == null || req.refreshToken() == null || req.refreshToken().isBlank()) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                    .body(Map.of("error", "Refresh token obligatorio"));
        }
        try {
            Claims claims = jwtService.extraerClaims(req.refreshToken());
            if (!jwtService.esRefreshToken(claims)) {
                return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                        .body(Map.of("error", "Token inválido para renovación"));
            }
            CuentaSeguridad cuenta = repo.findByEmailIgnoreCase(claims.getSubject())
                    .orElse(null);
            if (cuenta == null) {
                return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                        .body(Map.of("error", "Cuenta no encontrada"));
            }
            return ResponseEntity.ok(respuestaConTokens(cuenta));
        } catch (JwtException e) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                    .body(Map.of("error", "Refresh token inválido o vencido"));
        }
    }

    private Map<String, String> respuestaConTokens(CuentaSeguridad c) {
        String token = jwtService.generarToken(c.getEmail(), c.getRol().name());
        String refreshToken = jwtService.generarRefreshToken(c.getEmail());
        return Map.of(
                "token", token,
                "refreshToken", refreshToken,
                "rol", c.getRol().name(),
                "email", c.getEmail());
    }
}
