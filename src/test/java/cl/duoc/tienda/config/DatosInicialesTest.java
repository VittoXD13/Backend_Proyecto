package cl.duoc.tienda.config;

import cl.duoc.tienda.modelo.Producto;
import cl.duoc.tienda.repositorio.ProductoRepository;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;
import org.junit.jupiter.api.Test;
import org.springframework.boot.CommandLineRunner;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.mockito.Mockito.mock;

class DatosInicialesTest {
    @Test
    void cargaOchoProductosSoloCuandoElCatalogoEstaVacio() throws Exception {
        ProductoRepository repository = mock(ProductoRepository.class);
        when(repository.count()).thenReturn(0L);
        AtomicInteger cantidadCargada = new AtomicInteger();
        when(repository.saveAll(anyList())).thenAnswer(invocation -> {
            Iterable<Producto> productos = invocation.getArgument(0);
            List<Producto> resultado = new ArrayList<>();
            productos.forEach(resultado::add);
            cantidadCargada.set(resultado.size());
            return resultado;
        });

        CommandLineRunner inicializador = new DatosIniciales().cargarProductos(repository);
        inicializador.run();

        verify(repository).saveAll(anyList());
        assertThat(cantidadCargada).hasValue(8);
    }

    @Test
    void noDuplicaProductosSiElCatalogoYaTieneDatos() throws Exception {
        ProductoRepository repository = mock(ProductoRepository.class);
        when(repository.count()).thenReturn(1L);

        new DatosIniciales().cargarProductos(repository).run();

        verify(repository, never()).saveAll(anyList());
    }
}
