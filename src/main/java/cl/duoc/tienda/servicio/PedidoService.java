package cl.duoc.tienda.servicio;

import cl.duoc.tienda.dto.LineaPedido;
import cl.duoc.tienda.dto.PedidoRequest;
import cl.duoc.tienda.dto.PedidoResponse;
import cl.duoc.tienda.error.BadRequestException;
import cl.duoc.tienda.error.ConflictException;
import cl.duoc.tienda.error.NotFoundException;
import cl.duoc.tienda.modelo.DetallePedido;
import cl.duoc.tienda.modelo.EstadoPedido;
import cl.duoc.tienda.modelo.Pedido;
import cl.duoc.tienda.modelo.Producto;
import cl.duoc.tienda.repositorio.PedidoRepository;
import cl.duoc.tienda.repositorio.ProductoRepository;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Instant;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class PedidoService {
    private final PedidoRepository pedidoRepository;
    private final ProductoRepository productoRepository;

    public PedidoService(
            PedidoRepository pedidoRepository,
            ProductoRepository productoRepository
    ) {
        this.pedidoRepository = pedidoRepository;
        this.productoRepository = productoRepository;
    }

    @Transactional
    public PedidoResponse crear(PedidoRequest request) {
        Set<Long> ids = new HashSet<>();
        for (LineaPedido linea : request.lineas()) {
            if (!ids.add(linea.productoId())) {
                throw new BadRequestException("Cada producto debe aparecer una sola vez en el pedido.");
            }
        }

        Map<Long, Producto> productos = new HashMap<>();
        request.lineas().stream()
                .map(LineaPedido::productoId)
                .sorted()
                .forEach(id -> productos.put(
                        id,
                        productoRepository.buscarParaCompra(id)
                                .orElseThrow(() -> new NotFoundException(
                                        "No existe el producto " + id + "."
                                ))
                ));

        BigDecimal total = BigDecimal.ZERO;
        List<DetallePedido> detalles = new ArrayList<>();

        for (LineaPedido linea : request.lineas()) {
            Producto producto = productos.get(linea.productoId());
            if (producto.getStock() < linea.cantidad()) {
                throw new ConflictException(
                        "Stock insuficiente para \"" + producto.getNombre()
                                + "\". Disponible: " + producto.getStock() + "."
                );
            }

            BigDecimal precioUnitario = producto.getPrecio()
                    .multiply(BigDecimal.valueOf(100L - producto.getDescuento()))
                    .divide(BigDecimal.valueOf(100), 0, RoundingMode.HALF_UP);
            BigDecimal subtotal = precioUnitario.multiply(BigDecimal.valueOf(linea.cantidad()));
            total = total.add(subtotal);
            producto.setStock(producto.getStock() - linea.cantidad());
            detalles.add(new DetallePedido(
                    producto.getId(),
                    producto.getNombre(),
                    linea.cantidad(),
                    precioUnitario,
                    subtotal
            ));
        }

        Pedido pedido = new Pedido(
                request.nombre().trim(),
                request.email().trim(),
                request.direccion().trim(),
                total,
                EstadoPedido.CONFIRMADO,
                Instant.now()
        );
        detalles.forEach(pedido::agregarLinea);
        return PedidoResponse.desde(pedidoRepository.saveAndFlush(pedido));
    }

    @Transactional(readOnly = true)
    public PedidoResponse buscar(Long id) {
        Pedido pedido = pedidoRepository.findById(id)
                .orElseThrow(() -> new NotFoundException("No existe el pedido " + id + "."));
        return PedidoResponse.desde(pedido);
    }
}
