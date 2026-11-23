package cl.duoc.tienda.servicio;

import cl.duoc.tienda.dto.ProductoRequest;
import cl.duoc.tienda.error.BadRequestException;
import cl.duoc.tienda.error.ConflictException;
import cl.duoc.tienda.error.NotFoundException;
import cl.duoc.tienda.modelo.Producto;
import cl.duoc.tienda.repositorio.ProductoRepository;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class ProductoService {
    private final ProductoRepository productoRepository;

    public ProductoService(ProductoRepository productoRepository) {
        this.productoRepository = productoRepository;
    }

    @Transactional(readOnly = true)
    public List<Producto> listar() {
        return productoRepository.findAllByOrderByOrdenAscIdAsc();
    }

    @Transactional(readOnly = true)
    public Producto buscar(Long id) {
        return productoRepository.findById(id)
                .orElseThrow(() -> new NotFoundException("No existe el producto " + id + "."));
    }

    @Transactional
    public Producto crear(ProductoRequest request) {
        int orden = request.orden() == null
                ? productoRepository.findAll().stream()
                    .mapToInt(Producto::getOrden)
                    .max()
                    .orElse(-1) + 1
                : request.orden();
        Producto producto = new Producto(
                request.nombre().trim(),
                request.descripcion().trim(),
                request.precio(),
                valorDescuento(request),
                request.stock(),
                request.categoria().trim(),
                request.imagen().trim(),
                orden
        );
        return productoRepository.save(producto);
    }

    @Transactional
    public Producto actualizar(Long id, ProductoRequest request) {
        Producto producto = buscar(id);
        producto.setNombre(request.nombre().trim());
        producto.setDescripcion(request.descripcion().trim());
        producto.setPrecio(request.precio());
        producto.setDescuento(valorDescuento(request));
        producto.setStock(request.stock());
        producto.setCategoria(request.categoria().trim());
        producto.setImagen(request.imagen().trim());
        if (request.orden() != null) {
            producto.setOrden(request.orden());
        }
        return productoRepository.save(producto);
    }

    @Transactional
    public void eliminar(Long id) {
        Producto producto = buscar(id);
        productoRepository.delete(producto);
    }

    @Transactional
    public List<Producto> reordenar(List<Long> ids) {
        if (ids == null) {
            throw new BadRequestException("Debes enviar la lista ordenada de productos.");
        }
        if (new HashSet<>(ids).size() != ids.size()) {
            throw new BadRequestException("La lista de orden contiene productos repetidos.");
        }

        List<Producto> productos = productoRepository.findAllByOrderByOrdenAscIdAsc();
        Set<Long> idsActuales = new HashSet<>();
        productos.forEach(producto -> idsActuales.add(producto.getId()));
        Set<Long> idsRecibidos = new HashSet<>(ids);

        if (!idsActuales.containsAll(idsRecibidos)) {
            throw new NotFoundException("La lista contiene un producto que no existe.");
        }
        if (!idsActuales.equals(idsRecibidos)) {
            throw new ConflictException("La lista debe incluir todos los productos del catálogo.");
        }

        java.util.Map<Long, Producto> porId = productos.stream()
                .collect(java.util.stream.Collectors.toMap(Producto::getId, producto -> producto));
        for (int indice = 0; indice < ids.size(); indice++) {
            porId.get(ids.get(indice)).setOrden(indice);
        }
        productoRepository.saveAll(productos);
        return productoRepository.findAllByOrderByOrdenAscIdAsc();
    }

    private int valorDescuento(ProductoRequest request) {
        return request.descuento() == null ? 0 : request.descuento();
    }
}
