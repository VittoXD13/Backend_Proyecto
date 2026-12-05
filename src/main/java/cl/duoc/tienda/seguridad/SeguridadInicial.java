package cl.duoc.tienda.seguridad;

import org.springframework.boot.CommandLineRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

@Component
public class SeguridadInicial implements CommandLineRunner {

    private final CuentaSeguridadRepository repo;
    private final PasswordEncoder encoder;

    public SeguridadInicial(CuentaSeguridadRepository repo, PasswordEncoder encoder) {
        this.repo = repo;
        this.encoder = encoder;
    }

    @Override
    public void run(String... args) {
        crearSiNoExiste("jefe@tienda.cl", "Jefe1234", Rol.JEFE);
        crearSiNoExiste("empleado@tienda.cl", "Empleado1234", Rol.EMPLEADO);
        crearSiNoExiste("cliente@tienda.cl", "Cliente1234", Rol.CLIENTE);
    }

    private void crearSiNoExiste(String email, String password, Rol rol) {
        if (!repo.existsByEmail(email)) {
            repo.save(new CuentaSeguridad(email, encoder.encode(password), rol));
        }
    }
}