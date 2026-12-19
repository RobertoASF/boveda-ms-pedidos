package cl.boveda.pedidos.dto;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Set;

import cl.boveda.pedidos.entity.EstadoPedido;
import cl.boveda.pedidos.entity.MetodoEnvio;

public record PedidoResponse(
    Long id,
    Long usuarioId,
    String nombreUsuario,
    EstadoPedido estado,
    Set<EstadoPedido> siguientesEstados,
    MetodoEnvio metodoEnvio,
    String destinatario,
    String telefono,
    String direccion,
    String comuna,
    String region,
    String notas,
    Integer subtotal,
    Integer costoEnvio,
    Integer total,
    String codigoPago,
    LocalDateTime fechaCreacion,
    LocalDateTime fechaPago,
    List<DetalleResponse> detalles,
    List<HistorialResponse> historial) {
}
