package cl.boveda.pedidos.entity;

import java.util.Set;

/**
 * Ciclo de vida del pedido. Cada estado declara a cuáles puede pasar, así una transición
 * inválida (por ejemplo, de ENTREGADO a PAGADO) se rechaza en un solo lugar.
 */
public enum EstadoPedido {
    PENDIENTE,
    PAGADO,
    ENVIADO,
    ENTREGADO,
    CANCELADO;

    public Set<EstadoPedido> siguientes() {
        return switch (this) {
            case PENDIENTE -> Set.of(PAGADO, CANCELADO);
            case PAGADO -> Set.of(ENVIADO, CANCELADO);
            case ENVIADO -> Set.of(ENTREGADO);
            case ENTREGADO, CANCELADO -> Set.of();
        };
    }

    public boolean puedePasarA(EstadoPedido destino) {
        return siguientes().contains(destino);
    }
}
