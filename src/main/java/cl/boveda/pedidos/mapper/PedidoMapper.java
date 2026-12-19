package cl.boveda.pedidos.mapper;

import cl.boveda.pedidos.dto.DetalleResponse;
import cl.boveda.pedidos.dto.HistorialResponse;
import cl.boveda.pedidos.dto.PedidoResponse;
import cl.boveda.pedidos.entity.DetallePedido;
import cl.boveda.pedidos.entity.HistorialEstado;
import cl.boveda.pedidos.entity.Pedido;

public final class PedidoMapper {

    private PedidoMapper() {
    }

    public static PedidoResponse aRespuesta(Pedido pedido) {
        return new PedidoResponse(
            pedido.getId(),
            pedido.getUsuarioId(),
            pedido.getNombreUsuario(),
            pedido.getEstado(),
            pedido.getEstado().siguientes(),
            pedido.getMetodoEnvio(),
            pedido.getDestinatario(),
            pedido.getTelefono(),
            pedido.getDireccion(),
            pedido.getComuna(),
            pedido.getRegion(),
            pedido.getNotas(),
            pedido.getSubtotal(),
            pedido.getCostoEnvio(),
            pedido.getTotal(),
            pedido.getCodigoPago(),
            pedido.getFechaCreacion(),
            pedido.getFechaPago(),
            pedido.getDetalles().stream().map(PedidoMapper::aRespuesta).toList(),
            pedido.getHistorial().stream().map(PedidoMapper::aRespuesta).toList());
    }

    public static DetalleResponse aRespuesta(DetallePedido detalle) {
        return new DetalleResponse(detalle.getProductoId(), detalle.getSku(), detalle.getNombreProducto(),
            detalle.getPrecioUnitario(), detalle.getCantidad(), detalle.subtotal());
    }

    public static HistorialResponse aRespuesta(HistorialEstado registro) {
        return new HistorialResponse(registro.getEstado(), registro.getAutor(), registro.getComentario(), registro.getFecha());
    }

    public static String limpiar(String texto) {
        if (texto == null) {
            return null;
        }
        String limpio = texto.trim();
        return limpio.isEmpty() ? null : limpio;
    }
}
