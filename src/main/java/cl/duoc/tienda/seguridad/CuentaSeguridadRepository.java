package cl.duoc.tienda.seguridad;

import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface CuentaSeguridadRepository extends JpaRepository<CuentaSeguridad, Long> {
    Optional<CuentaSeguridad> findByEmailIgnoreCase(String email);
    boolean existsByEmailIgnoreCase(String email);
}