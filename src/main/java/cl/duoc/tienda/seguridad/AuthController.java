package cl.duoc.tienda.seguridad;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.JwtException;
import java.util.Map;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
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

    @PostMapping("/login")
    public ResponseEntity<?> login(@RequestBody Credenciales req) {
        try {
            authManager.authenticate(
                    new UsernamePasswordAuthenticationToken(req.email(), req.password()));
        } catch (AuthenticationException e) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                    .body(Map.of("error", "Credenciales inválidas"));
        }
        CuentaSeguridad c = repo.findByEmail(req.email()).orElseThrow();
        return ResponseEntity.ok(respuestaConTokens(c));
    }

    // El registro público SIEMPRE crea clientes
    @PostMapping("/registro")
    public ResponseEntity<?> registro(@RequestBody Credenciales req) {
        if (req.email() == null || req.email().isBlank()
                || req.password() == null || req.password().length() < 6) {
            return ResponseEntity.badRequest()
                    .body(Map.of("error", "Email y contraseña (mínimo 6 caracteres) son obligatorios"));
        }
        String emailNormalizado = req.email().trim().toLowerCase();
        if (repo.existsByEmail(emailNormalizado)) {
            return ResponseEntity.status(HttpStatus.CONFLICT)
                    .body(Map.of("error", "Ese email ya está registrado"));
        }
        CuentaSeguridad creada = repo.save(
                new CuentaSeguridad(emailNormalizado, encoder.encode(req.password()), Rol.CLIENTE));
        Map<String, String> respuesta = new java.util.LinkedHashMap<>(respuestaConTokens(creada));
        respuesta.put("mensaje", "Cuenta creada");
        return ResponseEntity.status(HttpStatus.CREATED).body(respuesta);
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
            CuentaSeguridad cuenta = repo.findByEmail(claims.getSubject())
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

    @GetMapping("/me")
    public ResponseEntity<?> me(Authentication authentication) {
        if (authentication == null) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                    .body(Map.of("error", "No autenticado"));
        }
        CuentaSeguridad cuenta = repo.findByEmail(authentication.getName()).orElse(null);
        if (cuenta == null) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                    .body(Map.of("error", "Cuenta no encontrada"));
        }
        return ResponseEntity.ok(Map.of(
                "email", cuenta.getEmail(),
                "rol", cuenta.getRol().name()));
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
