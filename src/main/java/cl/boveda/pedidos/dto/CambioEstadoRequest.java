package cl.boveda.pedidos.dto;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import cl.boveda.pedidos.entity.EstadoPedido;

public record CambioEstadoRequest(
    @NotNull(message = "Indica el nuevo estado") EstadoPedido estado,
    @Size(max = 300, message = "El comentario admite hasta 300 caracteres") String comentario) {
}
