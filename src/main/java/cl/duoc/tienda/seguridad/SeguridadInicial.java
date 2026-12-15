package cl.duoc.tienda.seguridad;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.CommandLineRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

@Component
public class SeguridadInicial implements CommandLineRunner {

    private final CuentaSeguridadRepository repo;
    private final PasswordEncoder encoder;
    private final boolean bootstrapEnabled;
    private final String jefeEmail;
    private final String jefePassword;
    private final String empleadoEmail;
    private final String empleadoPassword;
    private final String clienteEmail;
    private final String clientePassword;

    public SeguridadInicial(
            CuentaSeguridadRepository repo,
            PasswordEncoder encoder,
            @Value("${security.bootstrap.enabled:false}") boolean bootstrapEnabled,
            @Value("${security.bootstrap.jefe.email:}") String jefeEmail,
            @Value("${security.bootstrap.jefe.password:}") String jefePassword,
            @Value("${security.bootstrap.empleado.email:}") String empleadoEmail,
            @Value("${security.bootstrap.empleado.password:}") String empleadoPassword,
            @Value("${security.bootstrap.cliente.email:}") String clienteEmail,
            @Value("${security.bootstrap.cliente.password:}") String clientePassword
    ) {
        this.repo = repo;
        this.encoder = encoder;
        this.bootstrapEnabled = bootstrapEnabled;
        this.jefeEmail = jefeEmail;
        this.jefePassword = jefePassword;
        this.empleadoEmail = empleadoEmail;
        this.empleadoPassword = empleadoPassword;
        this.clienteEmail = clienteEmail;
        this.clientePassword = clientePassword;
    }

    @Override
    public void run(String... args) {
        if (!bootstrapEnabled) {
            return;
        }
        crearSiNoExiste(jefeEmail, jefePassword, Rol.JEFE);
        crearSiNoExiste(empleadoEmail, empleadoPassword, Rol.EMPLEADO);
        crearSiNoExiste(clienteEmail, clientePassword, Rol.CLIENTE);
    }

    private void crearSiNoExiste(String email, String password, Rol rol) {
        if (email == null || email.isBlank() || password == null || password.isBlank()) {
            throw new IllegalStateException(
                    "El aprovisionamiento inicial requiere email y password por variables de entorno."
            );
        }
        if (!repo.existsByEmailIgnoreCase(email)) {
            repo.save(new CuentaSeguridad(email, encoder.encode(password), rol));
        }
    }
}