package cl.duoc.tienda.modelo;

import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.OneToMany;
import jakarta.persistence.OrderBy;
import jakarta.persistence.Table;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

@Entity
@Table(name = "pedidos")
public class Pedido {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 120)
    private String clienteNombre;

    @Column(nullable = false, length = 180)
    private String clienteEmail;

    @Column(nullable = false, length = 300)
    private String direccionDespacho;

    @Column(nullable = false, precision = 12, scale = 2)
    private BigDecimal total;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private EstadoPedido estado;

    @Column(nullable = false)
    private Instant creadoEn;

    @OneToMany(mappedBy = "pedido", cascade = CascadeType.ALL, orphanRemoval = true)
    @OrderBy("id ASC")
    private List<DetallePedido> lineas = new ArrayList<>();

    protected Pedido() {
    }

    public Pedido(
            String clienteNombre,
            String clienteEmail,
            String direccionDespacho,
            BigDecimal total,
            EstadoPedido estado,
            Instant creadoEn
    ) {
        this.clienteNombre = clienteNombre;
        this.clienteEmail = clienteEmail;
        this.direccionDespacho = direccionDespacho;
        this.total = total;
        this.estado = estado;
        this.creadoEn = creadoEn;
    }

    public void agregarLinea(DetallePedido linea) {
        lineas.add(linea);
        linea.setPedido(this);
    }

    public void actualizarDatos(
            String clienteNombre,
            String clienteEmail,
            String direccionDespacho,
            BigDecimal total
    ) {
        this.clienteNombre = clienteNombre;
        this.clienteEmail = clienteEmail;
        this.direccionDespacho = direccionDespacho;
        this.total = total;
    }

    public void reemplazarLineas(List<DetallePedido> nuevasLineas) {
        lineas.clear();
        nuevasLineas.forEach(this::agregarLinea);
    }

    public Long getId() {
        return id;
    }

    public String getClienteNombre() {
        return clienteNombre;
    }

    public String getClienteEmail() {
        return clienteEmail;
    }

    public String getDireccionDespacho() {
        return direccionDespacho;
    }

    public BigDecimal getTotal() {
        return total;
    }

    public EstadoPedido getEstado() {
        return estado;
    }

    public Instant getCreadoEn() {
        return creadoEn;
    }

    public List<DetallePedido> getLineas() {
        return lineas;
    }
}
