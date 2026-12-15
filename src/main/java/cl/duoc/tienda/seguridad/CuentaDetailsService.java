package cl.duoc.tienda.seguridad;

import org.springframework.security.core.userdetails.User;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.stereotype.Service;

@Service
public class CuentaDetailsService implements UserDetailsService {

    private final CuentaSeguridadRepository repo;

    public CuentaDetailsService(CuentaSeguridadRepository repo) {
        this.repo = repo;
    }

    @Override
    public UserDetails loadUserByUsername(String email) throws UsernameNotFoundException {
        CuentaSeguridad c = repo.findByEmailIgnoreCase(email)
                .orElseThrow(() -> new UsernameNotFoundException("Cuenta no encontrada"));
        return User.withUsername(c.getEmail())
                .password(c.getPassword())
                .roles(c.getRol().name())
                .build();
    }
}