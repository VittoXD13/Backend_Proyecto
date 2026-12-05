package cl.duoc.tienda.seguridad;

import java.util.Map;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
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
        String token = jwtService.generarToken(c.getEmail(), c.getRol().name());
        return ResponseEntity.ok(Map.of(
                "token", token,
                "rol", c.getRol().name(),
                "email", c.getEmail()));
    }

    // El registro público SIEMPRE crea clientes
    @PostMapping("/registro")
    public ResponseEntity<?> registro(@RequestBody Credenciales req) {
        if (req.email() == null || req.email().isBlank()
                || req.password() == null || req.password().length() < 6) {
            return ResponseEntity.badRequest()
                    .body(Map.of("error", "Email y contraseña (mínimo 6 caracteres) son obligatorios"));
        }
        if (repo.existsByEmail(req.email())) {
            return ResponseEntity.status(HttpStatus.CONFLICT)
                    .body(Map.of("error", "Ese email ya está registrado"));
        }
        repo.save(new CuentaSeguridad(req.email(), encoder.encode(req.password()), Rol.CLIENTE));
        return ResponseEntity.status(HttpStatus.CREATED).body(Map.of("mensaje", "Cuenta creada"));
    }
}