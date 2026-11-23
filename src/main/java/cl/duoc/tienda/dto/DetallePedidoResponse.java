package cl.duoc.tienda.dto;

import cl.duoc.tienda.modelo.DetallePedido;
import java.math.BigDecimal;

public record DetallePedidoResponse(
        Long productoId,
        String nombreProducto,
        int cantidad,
        BigDecimal precioUnitario,
        BigDecimal subtotal
) {
    public static DetallePedidoResponse desde(DetallePedido linea) {
        return new DetallePedidoResponse(
                linea.getProductoId(),
                linea.getNombreProducto(),
                linea.getCantidad(),
                linea.getPrecioUnitario(),
                linea.getSubtotal()
        );
    }
}
