package cl.duoc.tienda.dto;

import cl.duoc.tienda.modelo.EstadoPedido;
import cl.duoc.tienda.modelo.Pedido;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;

public record PedidoResponse(
        Long id,
        String nombre,
        String email,
        String direccion,
        BigDecimal total,
        EstadoPedido estado,
        Instant creadoEn,
        List<DetallePedidoResponse> lineas
) {
    public static PedidoResponse desde(Pedido pedido) {
        return new PedidoResponse(
                pedido.getId(),
                pedido.getClienteNombre(),
                pedido.getClienteEmail(),
                pedido.getDireccionDespacho(),
                pedido.getTotal(),
                pedido.getEstado(),
                pedido.getCreadoEn(),
                pedido.getLineas().stream().map(DetallePedidoResponse::desde).toList()
        );
    }
}
