package cl.boveda.pedidos.entity;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;

class EstadoPedidoTest {

    @Test
    void transicionesPermitidas() {
        assertThat(EstadoPedido.PENDIENTE.siguientes()).containsExactlyInAnyOrder(EstadoPedido.PAGADO, EstadoPedido.CANCELADO);
        assertThat(EstadoPedido.PAGADO.puedePasarA(EstadoPedido.ENVIADO)).isTrue();
        assertThat(EstadoPedido.ENVIADO.puedePasarA(EstadoPedido.ENTREGADO)).isTrue();
    }

    @Test
    void transicionesRechazadas() {
        assertThat(EstadoPedido.ENVIADO.puedePasarA(EstadoPedido.CANCELADO)).isFalse();
        assertThat(EstadoPedido.ENTREGADO.siguientes()).isEmpty();
        assertThat(EstadoPedido.CANCELADO.puedePasarA(EstadoPedido.PAGADO)).isFalse();
    }
}
