package cl.duoc.tienda.repositorio;

import cl.duoc.tienda.modelo.Pedido;
import org.springframework.data.jpa.repository.JpaRepository;

public interface PedidoRepository extends JpaRepository<Pedido, Long> {
}
