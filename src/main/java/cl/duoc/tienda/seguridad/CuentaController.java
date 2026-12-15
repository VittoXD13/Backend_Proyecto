package cl.duoc.tienda.seguridad;

import java.util.List;
import java.util.Map;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/cuentas")
public class CuentaController {

    private final CuentaSeguridadRepository repo;
    private final PasswordEncoder encoder;

    public CuentaController(CuentaSeguridadRepository repo, PasswordEncoder encoder) {
        this.repo = repo;
        this.encoder = encoder;
    }

    public record NuevaCuenta(String email, String password, Rol rol) {}

    @GetMapping
    public List<Map<String, Object>> listar() {
        return repo.findAll().stream()
                .map(c -> Map.<String, Object>of(
                        "id", c.getId(),
                        "email", c.getEmail(),
                        "rol", c.getRol().name()))
                .toList();
    }

    @PostMapping
    public ResponseEntity<?> crear(@RequestBody NuevaCuenta req) {
        if (req.email() == null || req.password() == null || req.rol() == null) {
            return ResponseEntity.badRequest()
                    .body(Map.of("error", "email, password y rol son obligatorios"));
        }
        if (repo.existsByEmailIgnoreCase(req.email())) {
            return ResponseEntity.status(HttpStatus.CONFLICT)
                    .body(Map.of("error", "Ese email ya está registrado"));
        }
        repo.save(new CuentaSeguridad(req.email(), encoder.encode(req.password()), req.rol()));
        return ResponseEntity.status(HttpStatus.CREATED).body(Map.of("mensaje", "Cuenta creada"));
    }
}