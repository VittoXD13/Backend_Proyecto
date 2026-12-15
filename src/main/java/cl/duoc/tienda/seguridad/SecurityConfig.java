package cl.duoc.tienda.seguridad;

import static org.springframework.security.web.util.matcher.AntPathRequestMatcher.antMatcher;

import jakarta.servlet.http.HttpServletResponse;
import java.util.List;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.config.Customizer;
import org.springframework.security.config.annotation.authentication.configuration.AuthenticationConfiguration;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;
import org.springframework.web.cors.CorsConfiguration;
import org.springframework.web.cors.CorsConfigurationSource;
import org.springframework.web.cors.UrlBasedCorsConfigurationSource;

@Configuration
@EnableWebSecurity
@EnableMethodSecurity
public class SecurityConfig {

    private final JwtFilter jwtFilter;

    public SecurityConfig(JwtFilter jwtFilter) {
        this.jwtFilter = jwtFilter;
    }

    @Bean
    public SecurityFilterChain filterChain(HttpSecurity http) throws Exception {
        http
                .csrf(csrf -> csrf.disable())
                .cors(Customizer.withDefaults())
                .sessionManagement(s -> s.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                .headers(h -> h.frameOptions(f -> f.sameOrigin()))
                .exceptionHandling(e -> e.authenticationEntryPoint(
                        (req, res, ex) -> res.sendError(HttpServletResponse.SC_UNAUTHORIZED)))
                .authorizeHttpRequests(auth -> auth
                        // Públicas
                        .requestMatchers(antMatcher("/api/auth/me")).authenticated()
                        .requestMatchers(antMatcher("/api/auth/**")).permitAll()
                        .requestMatchers(antMatcher("/swagger-ui/**")).permitAll()
                        .requestMatchers(antMatcher("/swagger-ui.html")).permitAll()
                        .requestMatchers(antMatcher("/v3/api-docs/**")).permitAll()
                        .requestMatchers(antMatcher("/api-docs/**")).permitAll()
                        .requestMatchers(antMatcher("/h2-console/**")).permitAll()

                        // Solo el jefe administra cuentas
                        .requestMatchers(antMatcher("/api/cuentas/**")).hasRole("JEFE")

                        // Catálogo público para lectura; escritura solo JEFE o EMPLEADO
                        .requestMatchers(antMatcher(HttpMethod.GET, "/api/v1/productos/**")).permitAll()
                        .requestMatchers(antMatcher(HttpMethod.POST, "/api/v1/productos/**")).hasAnyRole("JEFE", "EMPLEADO")
                        .requestMatchers(antMatcher(HttpMethod.PUT, "/api/v1/productos/**")).hasAnyRole("JEFE", "EMPLEADO")
                        .requestMatchers(antMatcher(HttpMethod.DELETE, "/api/v1/productos/**")).hasAnyRole("JEFE", "EMPLEADO")

                        // Pedidos
                        .requestMatchers(antMatcher(HttpMethod.GET, "/api/v1/pedidos")).hasAnyRole("JEFE", "EMPLEADO")
                        .requestMatchers(antMatcher(HttpMethod.GET, "/api/v1/pedidos/*"))
                        .hasAnyRole("JEFE", "EMPLEADO", "CLIENTE")
                        .requestMatchers(antMatcher(HttpMethod.POST, "/api/v1/pedidos"))
                        .hasAnyRole("JEFE", "EMPLEADO", "CLIENTE")
                        .requestMatchers(antMatcher(HttpMethod.PUT, "/api/v1/pedidos/*")).hasAnyRole("JEFE", "EMPLEADO")
                        .requestMatchers(antMatcher(HttpMethod.DELETE, "/api/v1/pedidos/*")).hasRole("JEFE")

                        .anyRequest().authenticated())
                .addFilterBefore(jwtFilter, UsernamePasswordAuthenticationFilter.class);
        return http.build();
    }

    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }

    @Bean
    public AuthenticationManager authenticationManager(AuthenticationConfiguration config) throws Exception {
        return config.getAuthenticationManager();
    }

    @Bean
    public CorsConfigurationSource corsConfigurationSource() {
        CorsConfiguration cfg = new CorsConfiguration();
        cfg.setAllowedOrigins(List.of(
                "http://localhost:5173",
                "http://127.0.0.1:5173",
                "http://localhost:4173",
                "http://127.0.0.1:4173",
                "http://localhost:3000"
        ));
        cfg.setAllowedMethods(List.of("GET", "POST", "PUT", "DELETE", "OPTIONS"));
        cfg.setAllowedHeaders(List.of("*"));
        UrlBasedCorsConfigurationSource source = new UrlBasedCorsConfigurationSource();
        source.registerCorsConfiguration("/**", cfg);
        return source;
    }
}