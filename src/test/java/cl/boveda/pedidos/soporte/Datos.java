package cl.boveda.pedidos.soporte;

import java.util.List;

import cl.boveda.pedidos.dto.ItemPedidoRequest;
import cl.boveda.pedidos.dto.PedidoRequest;
import cl.boveda.pedidos.entity.DetallePedido;
import cl.boveda.pedidos.entity.EstadoPedido;
import cl.boveda.pedidos.entity.MetodoEnvio;
import cl.boveda.pedidos.entity.Pedido;
import cl.boveda.pedidos.seguridad.UsuarioToken;

/** Pedidos sintéticos para las pruebas. */
public final class Datos {

    public static final UsuarioToken CLIENTE = new UsuarioToken(10L, "cliente", "CLIENTE");
    public static final UsuarioToken OTRO_CLIENTE = new UsuarioToken(11L, "otro", "CLIENTE");
    public static final UsuarioToken ADMIN = new UsuarioToken(1L, "admin", "ADMIN");

    private Datos() {
    }

    public static PedidoRequest despacho() {
        return new PedidoRequest(List.of(new ItemPedidoRequest(1L, 2), new ItemPedidoRequest(2L, 1)),
            MetodoEnvio.DESPACHO, " Ana Pérez ", "+56912345678", " Av. Libertador 1234 ", " Santiago ", " Metropolitana ", "  ");
    }

    public static PedidoRequest retiro() {
        return new PedidoRequest(List.of(new ItemPedidoRequest(1L, 1)),
            MetodoEnvio.RETIRO, "Ana Pérez", "+56912345678", null, null, null, "Retiro el sábado");
    }

    public static Pedido pedido(Long id, Long usuarioId, EstadoPedido estado) {
        Pedido pedido = new Pedido();
        pedido.setId(id);
        pedido.setUsuarioId(usuarioId);
        pedido.setNombreUsuario("cliente");
        pedido.setMetodoEnvio(MetodoEnvio.RETIRO);
        pedido.setDestinatario("Ana Pérez");
        pedido.setTelefono("+56912345678");
        pedido.setSubtotal(5980);
        pedido.setCostoEnvio(0);
        pedido.setTotal(5980);
        DetallePedido detalle = new DetallePedido();
        detalle.setProductoId(1L);
        detalle.setSku("PE-1");
        detalle.setNombreProducto("Sobre");
        detalle.setPrecioUnitario(2990);
        detalle.setCantidad(2);
        pedido.agregarDetalle(detalle);
        pedido.registrarEstado(estado, "cliente", null);
        return pedido;
    }
}
