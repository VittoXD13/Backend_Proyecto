package cl.duoc.tienda.seguridad;

import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface CuentaSeguridadRepository extends JpaRepository<CuentaSeguridad, Long> {
    Optional<CuentaSeguridad> findByEmail(String email);
    boolean existsByEmail(String email);
}