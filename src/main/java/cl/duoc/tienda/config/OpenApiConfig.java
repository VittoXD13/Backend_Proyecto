package cl.duoc.tienda.config;

import io.swagger.v3.oas.annotations.OpenAPIDefinition;
import io.swagger.v3.oas.annotations.info.Info;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import org.springframework.context.annotation.Configuration;

@Configuration
@OpenAPIDefinition(
        info = @Info(
                title = "Tienda Pokémon TCG API",
                version = "1.0.0",
                description = "API para catálogo, administración de productos y pedidos."
        ),
        security = @SecurityRequirement(name = "bearerAuth")
)
public class OpenApiConfig {
}
