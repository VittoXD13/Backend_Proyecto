package cl.duoc.tienda.config;

import cl.duoc.tienda.modelo.Producto;
import cl.duoc.tienda.repositorio.ProductoRepository;
import java.math.BigDecimal;
import java.util.List;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class DatosIniciales {
    @Bean
    CommandLineRunner cargarProductos(ProductoRepository repository) {
        return args -> {
            if (repository.count() > 0) {
                return;
            }

            repository.saveAll(List.of(
                    producto("ETB ACENDED HEROES", "Caja de entrenador de la expansión Ascended Heroes.", "80000", 15, 10, "ETB", "/images/productos_etb/etb_acended_heroes.jpg", 0),
                    producto("ETB CHAOS RISING", "Caja de entrenador de la expansión Chaos Rising.", "75000", 0, 10, "ETB", "/images/productos_etb/etb_chaos_rising.jpg", 1),
                    producto("ETB PERFECT ORDER", "Caja de entrenador de la expansión Perfect Order.", "90000", 20, 10, "ETB", "/images/productos_etb/etb_perfect_order.jpg", 2),
                    producto("ETB DELTA REIGN", "Caja de entrenador de la expansión Delta Reign.", "95000", 0, 10, "ETB", "/images/productos_etb/etb_delta_reign.png", 3),
                    producto("ETB PHANTHASMAL FLAMES", "Caja de entrenador de la expansión Phantasmal Flames.", "75000", 35, 10, "ETB", "/images/productos_etb/etb_phanthasmal_flames.webp", 4),
                    producto("ETB PITCH BLACK", "Caja de entrenador de la expansión Pitch Black.", "80000", 0, 10, "ETB", "/images/productos_etb/etb_pitch_black.webp", 5),
                    producto("Destined Rivals Battle box Español", "Mazo de 40 cartas listo para jugar.", "24990", 20, 15, "Battle box", "/images/productos_varios/Caja_de_Combina_y_Combate_de_Rivales_Predestinados.webp", 6),
                    producto("30th Celebration Booster Pack Inglés", "Sobre de 10 cartas de la colección 30th Celebration.", "9990", 0, 17, "Booster Pack", "/images/productos_varios/Pokemon_TCG_30th_Celebration_Booster_Wrap.webp", 7)
            ));
        };
    }

    private Producto producto(
            String nombre,
            String descripcion,
            String precio,
            int descuento,
            int stock,
            String categoria,
            String imagen,
            int orden
    ) {
        return new Producto(
                nombre,
                descripcion,
                new BigDecimal(precio),
                descuento,
                stock,
                categoria,
                imagen,
                orden
        );
    }
}
