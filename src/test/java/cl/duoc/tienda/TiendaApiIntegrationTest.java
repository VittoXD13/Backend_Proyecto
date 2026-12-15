package cl.duoc.tienda;

import cl.duoc.tienda.modelo.Producto;
import cl.duoc.tienda.repositorio.PedidoRepository;
import cl.duoc.tienda.repositorio.ProductoRepository;
import cl.duoc.tienda.seguridad.CuentaSeguridadRepository;
import java.math.BigDecimal;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.security.test.context.support.WithAnonymousUser;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.web.servlet.MockMvc;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.hasSize;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@WithMockUser(username = "jefe@tienda.cl", roles = "JEFE")
class TiendaApiIntegrationTest {
    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ProductoRepository productoRepository;

    @Autowired
    private PedidoRepository pedidoRepository;

    @Autowired
    private CuentaSeguridadRepository cuentaRepository;

    private Producto producto;

    @BeforeEach
    void prepararCatalogo() {
        pedidoRepository.deleteAll();
        productoRepository.deleteAll();
        producto = productoRepository.save(new Producto(
                "ETB de prueba",
                "Producto para pruebas de integración.",
                new BigDecimal("80000"),
                15,
                3,
                "ETB",
                "/etb.jpg",
                0
        ));
    }

    @Test
    void devuelveLaSesionAutenticadaConSuRolDelBackend() throws Exception {
        mockMvc.perform(get("/api/auth/me"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.email").value("jefe@tienda.cl"))
                .andExpect(jsonPath("$.rol").value("JEFE"));
    }

    @Test
    @WithAnonymousUser
    void protegeElEndpointDeSesionContraUsuariosAnonimos() throws Exception {
        mockMvc.perform(get("/api/auth/me"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void registraClienteYPermiteIniciarSesionConToken() throws Exception {
        String email = "registro-" + UUID.randomUUID() + "@example.com";
        String credenciales = """
                {"email":"%s","password":"clave-segura-123"}
                """.formatted(email);

        mockMvc.perform(post("/api/auth/registro")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(credenciales))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.token").isNotEmpty())
                .andExpect(jsonPath("$.rol").value("CLIENTE"))
                .andExpect(jsonPath("$.email").value(email));

        mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"email":"%s","password":"clave-segura-123"}
                                """.formatted(email.toUpperCase())))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.token").isNotEmpty())
                .andExpect(jsonPath("$.rol").value("CLIENTE"))
                .andExpect(jsonPath("$.email").value(email));

        mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"email":"%s","password":"incorrecta"}
                                """.formatted(email)))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.message").isNotEmpty());

        assertThat(cuentaRepository.existsByEmailIgnoreCase(email)).isTrue();
    }

    @Test
    void rechazaRegistroConCorreoDuplicadoOPasswordDebil() throws Exception {
        String email = "duplicado-" + UUID.randomUUID() + "@example.com";
        String registro = """
                {"email":"%s","password":"clave-segura-123"}
                """.formatted(email);
        mockMvc.perform(post("/api/auth/registro")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(registro))
                .andExpect(status().isCreated());

        mockMvc.perform(post("/api/auth/registro")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"email":"%s","password":"clave-segura-123"}
                                """.formatted(email.toUpperCase())))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.message").isNotEmpty());

        mockMvc.perform(post("/api/auth/registro")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"email":"debil@example.com","password":"123"}
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").isNotEmpty());
    }

    @Test
    void creaPedidoCalculaDescuentoYDescuentaStock() throws Exception {
        mockMvc.perform(post("/api/v1/pedidos")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "nombre": "Ana Pérez",
                                  "email": "ana@example.com",
                                  "direccion": "Calle 123",
                                  "lineas": [{"productoId": %d, "cantidad": 2}]
                                }
                                """.formatted(producto.getId())))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.total").value(136000))
                .andExpect(jsonPath("$.lineas", hasSize(1)))
                .andExpect(jsonPath("$.lineas[0].precioUnitario").value(68000))
                .andExpect(jsonPath("$.estado").value("CONFIRMADO"));

        assertThat(productoRepository.findById(producto.getId()).orElseThrow().getStock())
                .isEqualTo(1);
        assertThat(pedidoRepository.count()).isEqualTo(1);
    }

    @Test
    void responde400CuandoFaltanDatosDelCliente() throws Exception {
        mockMvc.perform(post("/api/v1/pedidos")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "nombre": "",
                                  "email": "correo-invalido",
                                  "direccion": "",
                                  "lineas": []
                                }
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.message").isNotEmpty());
    }

    @Test
    void responde404SiElProductoNoExiste() throws Exception {
        mockMvc.perform(post("/api/v1/pedidos")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "nombre": "Ana Pérez",
                                  "email": "ana@example.com",
                                  "direccion": "Calle 123",
                                  "lineas": [{"productoId": 999999, "cantidad": 1}]
                                }
                                """))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status").value(404));
    }

    @Test
    void responde409YNoGuardaPedidoSiNoHayStock() throws Exception {
        mockMvc.perform(post("/api/v1/pedidos")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "nombre": "Ana Pérez",
                                  "email": "ana@example.com",
                                  "direccion": "Calle 123",
                                  "lineas": [{"productoId": %d, "cantidad": 4}]
                                }
                                """.formatted(producto.getId())))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.status").value(409));

        assertThat(pedidoRepository.count()).isZero();
        assertThat(productoRepository.findById(producto.getId()).orElseThrow().getStock())
                .isEqualTo(3);
    }

    @Test
    void obtieneCatalogoDesdeLaBaseDeDatos() throws Exception {
        mockMvc.perform(get("/api/v1/productos"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].nombre").value("ETB de prueba"));
    }

    @Test
    void administraProductosYReordenaElCatalogo() throws Exception {
        String productoNuevo = """
                {
                  "nombre": "Sobre de prueba",
                  "descripcion": "Sobre de expansión.",
                  "precio": 5000,
                  "descuento": 0,
                  "stock": 10,
                  "categoria": "Sobre",
                  "imagen": "/sobre.jpg"
                }
                """;
        String location = mockMvc.perform(post("/api/v1/productos")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(productoNuevo))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.nombre").value("Sobre de prueba"))
                .andReturn()
                .getResponse()
                .getHeader("Location");
        long idNuevo = Long.parseLong(location.substring(location.lastIndexOf('/') + 1));

        mockMvc.perform(put("/api/v1/productos/{id}", idNuevo)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "nombre": "Sobre actualizado",
                                  "descripcion": "Descripción actualizada.",
                                  "precio": 6000,
                                  "descuento": 5,
                                  "stock": 8,
                                  "categoria": "Sobre",
                                  "imagen": "/sobre-actualizado.jpg"
                                }
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.nombre").value("Sobre actualizado"));

        mockMvc.perform(put("/api/v1/productos/orden")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("[" + idNuevo + "," + producto.getId() + "]"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].id").value(idNuevo))
                .andExpect(jsonPath("$[0].orden").value(0));

        mockMvc.perform(delete("/api/v1/productos/{id}", idNuevo))
                .andExpect(status().isNoContent());
        mockMvc.perform(get("/api/v1/productos/{id}", idNuevo))
                .andExpect(status().isNotFound());
    }

    @Test
    void listaActualizaYEliminaPedidosRestituyendoElStock() throws Exception {
        String location = mockMvc.perform(post("/api/v1/pedidos")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "nombre": "Ana Pérez",
                                  "email": "ana@example.com",
                                  "direccion": "Calle 123",
                                  "lineas": [{"productoId": %d, "cantidad": 2}]
                                }
                                """.formatted(producto.getId())))
                .andExpect(status().isCreated())
                .andReturn()
                .getResponse()
                .getHeader("Location");
        long id = Long.parseLong(location.substring(location.lastIndexOf('/') + 1));

        mockMvc.perform(get("/api/v1/pedidos"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(1)));

        mockMvc.perform(put("/api/v1/pedidos/{id}", id)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "nombre": "Ana Actualizada",
                                  "email": "ana@example.com",
                                  "direccion": "Calle 456",
                                  "lineas": [{"productoId": %d, "cantidad": 1}]
                                }
                                """.formatted(producto.getId())))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.nombre").value("Ana Actualizada"))
                .andExpect(jsonPath("$.total").value(68000));

        assertThat(productoRepository.findById(producto.getId()).orElseThrow().getStock())
                .isEqualTo(2);

        mockMvc.perform(delete("/api/v1/pedidos/{id}", id))
                .andExpect(status().isNoContent());
        mockMvc.perform(get("/api/v1/pedidos/{id}", id))
                .andExpect(status().isNotFound());

        assertThat(productoRepository.findById(producto.getId()).orElseThrow().getStock())
                .isEqualTo(3);
        assertThat(pedidoRepository.count()).isZero();
    }

    @Test
    void rechazaActualizacionDePedidoSinStockYConservaElPedido() throws Exception {
        String location = mockMvc.perform(post("/api/v1/pedidos")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "nombre": "Ana Pérez",
                                  "email": "ana@example.com",
                                  "direccion": "Calle 123",
                                  "lineas": [{"productoId": %d, "cantidad": 2}]
                                }
                                """.formatted(producto.getId())))
                .andExpect(status().isCreated())
                .andReturn()
                .getResponse()
                .getHeader("Location");
        long id = Long.parseLong(location.substring(location.lastIndexOf('/') + 1));

        mockMvc.perform(put("/api/v1/pedidos/{id}", id)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "nombre": "Ana Pérez",
                                  "email": "ana@example.com",
                                  "direccion": "Calle 123",
                                  "lineas": [{"productoId": %d, "cantidad": 4}]
                                }
                                """.formatted(producto.getId())))
                .andExpect(status().isConflict());

        mockMvc.perform(get("/api/v1/pedidos/{id}", id))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.lineas[0].cantidad").value(2));
        assertThat(productoRepository.findById(producto.getId()).orElseThrow().getStock())
                .isEqualTo(1);
    }

    @Test
    void publicaDocumentacionOpenApi() throws Exception {
        mockMvc.perform(get("/api-docs"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.info.title").value("Tienda Pokémon TCG API"));
    }
}
