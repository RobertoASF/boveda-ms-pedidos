package cl.boveda.pedidos.dto;

import cl.boveda.pedidos.entity.EstadoPedido;

public record ResumenResponse(EstadoPedido estado, long cantidad, long monto) {
}
