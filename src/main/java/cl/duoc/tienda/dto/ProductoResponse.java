package cl.duoc.tienda.dto;

import cl.duoc.tienda.modelo.Producto;
import java.math.BigDecimal;

public record ProductoResponse(
        Long id,
        String nombre,
        String descripcion,
        BigDecimal precio,
        int descuento,
        int stock,
        String categoria,
        String imagen,
        int orden
) {
    public static ProductoResponse desde(Producto producto) {
        return new ProductoResponse(
                producto.getId(),
                producto.getNombre(),
                producto.getDescripcion(),
                producto.getPrecio(),
                producto.getDescuento(),
                producto.getStock(),
                producto.getCategoria(),
                producto.getImagen(),
                producto.getOrden()
        );
    }
}
