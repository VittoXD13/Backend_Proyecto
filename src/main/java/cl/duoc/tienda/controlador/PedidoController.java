package cl.duoc.tienda.controlador;

import cl.duoc.tienda.dto.PedidoRequest;
import cl.duoc.tienda.dto.PedidoResponse;
import cl.duoc.tienda.servicio.PedidoService;
import jakarta.validation.Valid;
import java.net.URI;
import java.util.List;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/pedidos")
public class PedidoController {
    private final PedidoService pedidoService;

    public PedidoController(PedidoService pedidoService) {
        this.pedidoService = pedidoService;
    }

    @GetMapping
    public List<PedidoResponse> listar() {
        return pedidoService.listar();
    }

    @PostMapping
    public ResponseEntity<PedidoResponse> crear(@Valid @RequestBody PedidoRequest request) {
        PedidoResponse pedido = pedidoService.crear(request);
        return ResponseEntity
                .created(URI.create("/api/v1/pedidos/" + pedido.id()))
                .body(pedido);
    }

    @GetMapping("/{id}")
    @PreAuthorize("isAuthenticated()")
    public PedidoResponse buscar(@PathVariable Long id, Authentication authentication) {
        return pedidoService.buscar(id, authentication);
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasAnyRole('JEFE', 'EMPLEADO')")
    public PedidoResponse actualizar(
            @PathVariable Long id,
            @Valid @RequestBody PedidoRequest request
    ) {
        return pedidoService.actualizar(id, request);
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasRole('JEFE')")
    public ResponseEntity<Void> eliminar(@PathVariable Long id) {
        pedidoService.eliminar(id);
        return ResponseEntity.noContent().build();
    }
}
