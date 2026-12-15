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
import java.util.Collection;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.springframework.stereotype.Service;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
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

    @Transactional(readOnly = true)
    public List<PedidoResponse> listar() {
        return pedidoRepository.findAllByOrderByCreadoEnDescIdDesc().stream()
                .map(PedidoResponse::desde)
                .toList();
    }

    @Transactional
    public PedidoResponse crear(PedidoRequest request) {
        validarLineasUnicas(request.lineas());

        Map<Long, Producto> productos = bloquearProductos(
                request.lineas().stream().map(LineaPedido::productoId).toList()
        );
        for (LineaPedido linea : request.lineas()) {
            if (!productos.containsKey(linea.productoId())) {
                throw new NotFoundException("No existe el producto " + linea.productoId() + ".");
            }
        }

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

            BigDecimal precioUnitario = precioConDescuento(producto);
            BigDecimal subtotal = precioUnitario.multiply(BigDecimal.valueOf(linea.cantidad()));
            total = total.add(subtotal);
            producto.setStock(producto.getStock() - linea.cantidad());
            detalles.add(crearDetalle(producto, linea, precioUnitario, subtotal));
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

    @Transactional
    public PedidoResponse actualizar(Long id, PedidoRequest request) {
        validarLineasUnicas(request.lineas());
        Pedido pedido = buscarParaActualizacion(id);

        Map<Long, Integer> cantidadesAnteriores = new HashMap<>();
        pedido.getLineas().forEach(linea ->
                cantidadesAnteriores.merge(linea.getProductoId(), linea.getCantidad(), Integer::sum)
        );
        Map<Long, Integer> cantidadesNuevas = new HashMap<>();
        request.lineas().forEach(linea -> cantidadesNuevas.put(linea.productoId(), linea.cantidad()));

        Set<Long> idsProductos = new HashSet<>(cantidadesAnteriores.keySet());
        idsProductos.addAll(cantidadesNuevas.keySet());
        Map<Long, Producto> productos = bloquearProductos(idsProductos);

        for (LineaPedido linea : request.lineas()) {
            if (!productos.containsKey(linea.productoId())) {
                throw new NotFoundException("No existe el producto " + linea.productoId() + ".");
            }
        }

        for (Long productoId : idsProductos) {
            Producto producto = productos.get(productoId);
            if (producto == null) {
                continue;
            }
            int stockDisponible = producto.getStock()
                    + cantidadesAnteriores.getOrDefault(productoId, 0);
            int cantidadNueva = cantidadesNuevas.getOrDefault(productoId, 0);
            if (stockDisponible < cantidadNueva) {
                throw new ConflictException(
                        "Stock insuficiente para \"" + producto.getNombre()
                                + "\". Disponible: " + stockDisponible + "."
                );
            }
            producto.setStock(stockDisponible - cantidadNueva);
        }

        BigDecimal total = BigDecimal.ZERO;
        List<DetallePedido> detalles = new ArrayList<>();
        for (LineaPedido linea : request.lineas()) {
            Producto producto = productos.get(linea.productoId());
            BigDecimal precioUnitario = precioConDescuento(producto);
            BigDecimal subtotal = precioUnitario.multiply(BigDecimal.valueOf(linea.cantidad()));
            total = total.add(subtotal);
            detalles.add(crearDetalle(producto, linea, precioUnitario, subtotal));
        }

        pedido.actualizarDatos(
                request.nombre().trim(),
                request.email().trim(),
                request.direccion().trim(),
                total
        );
        pedido.reemplazarLineas(detalles);
        return PedidoResponse.desde(pedidoRepository.saveAndFlush(pedido));
    }

    @Transactional
    public void eliminar(Long id) {
        Pedido pedido = buscarParaActualizacion(id);
        Map<Long, Integer> cantidades = new HashMap<>();
        pedido.getLineas().forEach(linea ->
                cantidades.merge(linea.getProductoId(), linea.getCantidad(), Integer::sum)
        );

        Map<Long, Producto> productos = bloquearProductos(cantidades.keySet());
        cantidades.forEach((productoId, cantidad) -> {
            Producto producto = productos.get(productoId);
            if (producto != null) {
                producto.setStock(producto.getStock() + cantidad);
            }
        });
        pedidoRepository.delete(pedido);
    }

    @Transactional(readOnly = true)
    public PedidoResponse buscar(Long id) {
        Pedido pedido = pedidoRepository.findById(id)
                .orElseThrow(() -> new NotFoundException("No existe el pedido " + id + "."));
        return PedidoResponse.desde(pedido);
    }

    @Transactional(readOnly = true)
    public PedidoResponse buscar(Long id, Authentication authentication) {
        Pedido pedido = pedidoRepository.findById(id)
                .orElseThrow(() -> new NotFoundException("No existe el pedido " + id + "."));

        boolean personal = authentication.getAuthorities().stream()
                .anyMatch(authority -> authority instanceof SimpleGrantedAuthority
                        && (authority.getAuthority().equals("ROLE_JEFE")
                        || authority.getAuthority().equals("ROLE_EMPLEADO")));
        if (!personal && !pedido.getClienteEmail()
                .equalsIgnoreCase(authentication.getName())) {
            throw new AccessDeniedException("No puedes consultar este pedido.");
        }
        return PedidoResponse.desde(pedido);
    }

    private Pedido buscarParaActualizacion(Long id) {
        return pedidoRepository.buscarParaActualizacion(id)
                .orElseThrow(() -> new NotFoundException("No existe el pedido " + id + "."));
    }

    private Map<Long, Producto> bloquearProductos(Collection<Long> ids) {
        Map<Long, Producto> productos = new HashMap<>();
        ids.stream()
                .sorted()
                .forEach(id -> productoRepository.buscarParaCompra(id)
                        .ifPresent(producto -> productos.put(id, producto)));
        return productos;
    }

    private void validarLineasUnicas(List<LineaPedido> lineas) {
        Set<Long> ids = new HashSet<>();
        for (LineaPedido linea : lineas) {
            if (!ids.add(linea.productoId())) {
                throw new BadRequestException("Cada producto debe aparecer una sola vez en el pedido.");
            }
        }
    }

    private BigDecimal precioConDescuento(Producto producto) {
        return producto.getPrecio()
                .multiply(BigDecimal.valueOf(100L - producto.getDescuento()))
                .divide(BigDecimal.valueOf(100), 0, RoundingMode.HALF_UP);
    }

    private DetallePedido crearDetalle(
            Producto producto,
            LineaPedido linea,
            BigDecimal precioUnitario,
            BigDecimal subtotal
    ) {
        return new DetallePedido(
                producto.getId(),
                producto.getNombre(),
                linea.cantidad(),
                precioUnitario,
                subtotal
        );
    }
}
