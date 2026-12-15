package cl.duoc.tienda.controlador;

import cl.duoc.tienda.dto.ProductoRequest;
import cl.duoc.tienda.dto.ProductoResponse;
import cl.duoc.tienda.modelo.Producto;
import cl.duoc.tienda.servicio.ProductoService;
import jakarta.validation.Valid;
import java.net.URI;
import java.util.List;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/productos")
public class ProductoController {
    private final ProductoService productoService;

    public ProductoController(ProductoService productoService) {
        this.productoService = productoService;
    }

    @GetMapping
    public List<ProductoResponse> listar() {
        return productoService.listar().stream().map(ProductoResponse::desde).toList();
    }

    @GetMapping("/{id}")
    public ProductoResponse buscar(@PathVariable Long id) {
        return ProductoResponse.desde(productoService.buscar(id));
    }

    @PostMapping
    @PreAuthorize("hasRole('JEFE')")
    public ResponseEntity<ProductoResponse> crear(@Valid @RequestBody ProductoRequest request) {
        Producto producto = productoService.crear(request);
        return ResponseEntity
                .created(URI.create("/api/v1/productos/" + producto.getId()))
                .body(ProductoResponse.desde(producto));
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasRole('JEFE')")
    public ProductoResponse actualizar(
            @PathVariable Long id,
            @Valid @RequestBody ProductoRequest request
    ) {
        return ProductoResponse.desde(productoService.actualizar(id, request));
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasRole('JEFE')")
    public ResponseEntity<Void> eliminar(@PathVariable Long id) {
        productoService.eliminar(id);
        return ResponseEntity.noContent().build();
    }

    @PutMapping("/orden")
    @PreAuthorize("hasRole('JEFE')")
    public List<ProductoResponse> reordenar(@RequestBody List<Long> ids) {
        return productoService.reordenar(ids).stream().map(ProductoResponse::desde).toList();
    }
}
