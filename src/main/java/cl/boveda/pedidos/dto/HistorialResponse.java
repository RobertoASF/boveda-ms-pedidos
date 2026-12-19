package cl.boveda.pedidos.dto;

import java.time.LocalDateTime;

import cl.boveda.pedidos.entity.EstadoPedido;

public record HistorialResponse(EstadoPedido estado, String autor, String comentario, LocalDateTime fecha) {
}
