package cl.boveda.pedidos.repository;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.test.context.ActiveProfiles;

import cl.boveda.pedidos.entity.EstadoPedido;
import cl.boveda.pedidos.entity.Pedido;
import cl.boveda.pedidos.soporte.Datos;

@DataJpaTest
@ActiveProfiles("test")
class PedidoRepositoryTest {

    @Autowired
    private PedidoRepository pedidos;

    @BeforeEach
    void preparar() {
        guardar(10L, EstadoPedido.PAGADO);
        guardar(10L, EstadoPedido.PAGADO);
        guardar(11L, EstadoPedido.PENDIENTE);
    }

    private void guardar(Long usuarioId, EstadoPedido estado) {
        Pedido pedido = Datos.pedido(null, usuarioId, estado);
        pedidos.saveAndFlush(pedido);
    }

    @Test
    void guardaDetallesEHistorialEnCascada() {
        Pedido guardado = pedidos.findByUsuarioIdOrderByIdDesc(11L).getFirst();
        assertThat(guardado.getDetalles()).hasSize(1);
        assertThat(guardado.getHistorial()).hasSize(1);
        assertThat(guardado.getFechaCreacion()).isNotNull();
    }

    @Test
    void filtraPorUsuarioYEstado() {
        assertThat(pedidos.findByUsuarioIdOrderByIdDesc(10L)).hasSize(2);
        assertThat(pedidos.findByEstadoOrderByIdDesc(EstadoPedido.PENDIENTE)).hasSize(1);
        assertThat(pedidos.findAllByOrderByIdDesc()).hasSize(3);
    }

    @Test
    void resumePorEstado() {
        assertThat(pedidos.resumenPorEstado())
            .filteredOn(fila -> fila.getEstado() == EstadoPedido.PAGADO)
            .singleElement()
            .satisfies(fila -> {
                assertThat(fila.getCantidad()).isEqualTo(2);
                assertThat(fila.getMonto()).isEqualTo(11960);
            });
    }
}
