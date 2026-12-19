package cl.boveda.pedidos.service;

import java.security.SecureRandom;
import java.time.LocalDateTime;
import java.util.List;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import cl.boveda.pedidos.cliente.CatalogoCliente;
import cl.boveda.pedidos.cliente.ItemReservado;
import cl.boveda.pedidos.cliente.ItemSolicitado;
import cl.boveda.pedidos.comun.RecursoNoEncontradoException;
import cl.boveda.pedidos.comun.ReglaNegocioException;
import cl.boveda.pedidos.dto.CambioEstadoRequest;
import cl.boveda.pedidos.dto.PedidoRequest;
import cl.boveda.pedidos.dto.PedidoResponse;
import cl.boveda.pedidos.dto.ResumenResponse;
import cl.boveda.pedidos.entity.DetallePedido;
import cl.boveda.pedidos.entity.EstadoPedido;
import cl.boveda.pedidos.entity.Pedido;
import cl.boveda.pedidos.mapper.PedidoMapper;
import cl.boveda.pedidos.repository.PedidoRepository;
import cl.boveda.pedidos.seguridad.UsuarioToken;
import cl.boveda.pedidos.service.envio.CalculoEnvio;
import cl.boveda.pedidos.service.envio.TarifasEnvio;

@Service
public class PedidoService {

    static final String ADMIN = "ADMIN";
    private static final Logger LOG = LoggerFactory.getLogger(PedidoService.class);
    private static final String LETRAS = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789";

    private final PedidoRepository pedidos;
    private final CatalogoCliente catalogo;
    private final TarifasEnvio tarifas;
    private final SecureRandom azar = new SecureRandom();

    public PedidoService(PedidoRepository pedidos, CatalogoCliente catalogo, TarifasEnvio tarifas) {
        this.pedidos = pedidos;
        this.catalogo = catalogo;
        this.tarifas = tarifas;
    }

    /**
     * Reserva el stock en ms-catalogo y guarda el pedido con los precios que devolvió el catálogo.
     * Si el guardado falla después de reservar, devuelve el stock para no dejarlo bloqueado.
     */
    @Transactional
    public PedidoResponse crear(PedidoRequest datos, UsuarioToken usuario) {
        CalculoEnvio envio = tarifas.para(datos.metodoEnvio());
        validarDireccion(datos, envio);
        List<ItemSolicitado> solicitados = datos.items().stream()
            .map(item -> new ItemSolicitado(item.productoId(), item.cantidad()))
            .toList();
        List<ItemReservado> reservados = catalogo.reservar(solicitados);
        try {
            Pedido pedido = armarPedido(datos, usuario, envio, reservados);
            return PedidoMapper.aRespuesta(pedidos.saveAndFlush(pedido));
        } catch (RuntimeException ex) {
            devolverStockSinFallar(solicitados);
            throw ex;
        }
    }

    @Transactional(readOnly = true)
    public List<PedidoResponse> misPedidos(Long usuarioId) {
        return pedidos.findByUsuarioIdOrderByIdDesc(usuarioId).stream().map(PedidoMapper::aRespuesta).toList();
    }

    @Transactional(readOnly = true)
    public PedidoResponse obtener(Long id, UsuarioToken usuario) {
        return PedidoMapper.aRespuesta(buscarVisible(id, usuario));
    }

    /** Pago simulado: no pide datos de pago, solo confirma el monto y emite un comprobante. */
    @Transactional
    public PedidoResponse pagar(Long id, UsuarioToken usuario) {
        Pedido pedido = buscarVisible(id, usuario);
        if (!pedido.getUsuarioId().equals(usuario.id())) {
            throw new ReglaNegocioException("Solo el comprador puede pagar el pedido", HttpStatus.FORBIDDEN);
        }
        if (pedido.getEstado() != EstadoPedido.PENDIENTE) {
            throw new ReglaNegocioException("El pedido ya no está pendiente de pago", HttpStatus.CONFLICT);
        }
        marcarPagado(pedido);
        pedido.registrarEstado(EstadoPedido.PAGADO, usuario.nombre(), "Pago simulado aprobado");
        return PedidoMapper.aRespuesta(pedido);
    }

    @Transactional
    public PedidoResponse cancelar(Long id, UsuarioToken usuario) {
        Pedido pedido = buscarVisible(id, usuario);
        boolean esAdministrador = usuario.tieneRol(ADMIN);
        if (!esAdministrador && pedido.getEstado() != EstadoPedido.PENDIENTE) {
            throw new ReglaNegocioException("Solo puedes cancelar pedidos pendientes de pago", HttpStatus.CONFLICT);
        }
        aplicarCancelacion(pedido, usuario.nombre(), esAdministrador ? "Cancelado por administración" : "Cancelado por el cliente");
        return PedidoMapper.aRespuesta(pedido);
    }

    @Transactional(readOnly = true)
    public List<PedidoResponse> listar(EstadoPedido estado) {
        List<Pedido> encontrados = estado == null ? pedidos.findAllByOrderByIdDesc() : pedidos.findByEstadoOrderByIdDesc(estado);
        return encontrados.stream().map(PedidoMapper::aRespuesta).toList();
    }

    @Transactional
    public PedidoResponse cambiarEstado(Long id, CambioEstadoRequest datos, UsuarioToken administrador) {
        Pedido pedido = buscar(id);
        String comentario = PedidoMapper.limpiar(datos.comentario());
        if (datos.estado() == EstadoPedido.CANCELADO) {
            aplicarCancelacion(pedido, administrador.nombre(), comentario);
            return PedidoMapper.aRespuesta(pedido);
        }
        validarTransicion(pedido, datos.estado());
        if (datos.estado() == EstadoPedido.PAGADO) {
            marcarPagado(pedido);
        }
        pedido.registrarEstado(datos.estado(), administrador.nombre(), comentario);
        return PedidoMapper.aRespuesta(pedido);
    }

    @Transactional(readOnly = true)
    public List<ResumenResponse> resumen() {
        return pedidos.resumenPorEstado().stream()
            .map(fila -> new ResumenResponse(fila.getEstado(), fila.getCantidad(), fila.getMonto()))
            .toList();
    }

    private Pedido armarPedido(PedidoRequest datos, UsuarioToken usuario, CalculoEnvio envio, List<ItemReservado> reservados) {
        Pedido pedido = new Pedido();
        pedido.setUsuarioId(usuario.id());
        pedido.setNombreUsuario(usuario.nombre());
        pedido.setMetodoEnvio(datos.metodoEnvio());
        pedido.setDestinatario(datos.destinatario().trim());
        pedido.setTelefono(datos.telefono());
        if (envio.requiereDireccion()) {
            pedido.setDireccion(datos.direccion().trim());
            pedido.setComuna(datos.comuna().trim());
            pedido.setRegion(datos.region().trim());
        }
        pedido.setNotas(PedidoMapper.limpiar(datos.notas()));
        reservados.forEach(item -> {
            DetallePedido detalle = new DetallePedido();
            detalle.setProductoId(item.productoId());
            detalle.setSku(item.sku());
            detalle.setNombreProducto(item.nombre());
            detalle.setPrecioUnitario(item.precioUnitario());
            detalle.setCantidad(item.cantidad());
            pedido.agregarDetalle(detalle);
        });
        int subtotal = pedido.getDetalles().stream().mapToInt(DetallePedido::subtotal).sum();
        int costoEnvio = envio.costo(subtotal);
        pedido.setSubtotal(subtotal);
        pedido.setCostoEnvio(costoEnvio);
        pedido.setTotal(subtotal + costoEnvio);
        pedido.registrarEstado(EstadoPedido.PENDIENTE, usuario.nombre(), "Pedido creado");
        return pedido;
    }

    private static void validarDireccion(PedidoRequest datos, CalculoEnvio envio) {
        if (envio.requiereDireccion() && (vacio(datos.direccion()) || vacio(datos.comuna()) || vacio(datos.region()))) {
            throw new ReglaNegocioException("Para despacho a domicilio indica dirección, comuna y región");
        }
    }

    private static boolean vacio(String texto) {
        return texto == null || texto.isBlank();
    }

    private void aplicarCancelacion(Pedido pedido, String autor, String comentario) {
        validarTransicion(pedido, EstadoPedido.CANCELADO);
        catalogo.liberar(pedido.getDetalles().stream()
            .map(detalle -> new ItemSolicitado(detalle.getProductoId(), detalle.getCantidad()))
            .toList());
        pedido.registrarEstado(EstadoPedido.CANCELADO, autor, comentario);
    }

    private static void validarTransicion(Pedido pedido, EstadoPedido destino) {
        if (!pedido.getEstado().puedePasarA(destino)) {
            throw new ReglaNegocioException(
                "No se puede pasar un pedido de " + pedido.getEstado() + " a " + destino, HttpStatus.CONFLICT);
        }
    }

    private void marcarPagado(Pedido pedido) {
        pedido.setFechaPago(LocalDateTime.now());
        pedido.setCodigoPago(String.format("BM-%06d-%s", pedido.getId(), codigoAleatorio()));
    }

    private String codigoAleatorio() {
        StringBuilder codigo = new StringBuilder(4);
        for (int i = 0; i < 4; i++) {
            codigo.append(LETRAS.charAt(azar.nextInt(LETRAS.length())));
        }
        return codigo.toString();
    }

    private void devolverStockSinFallar(List<ItemSolicitado> items) {
        try {
            catalogo.liberar(items);
        } catch (RuntimeException ex) {
            LOG.error("No se pudo devolver el stock reservado: {}", items, ex);
        }
    }

    /** Un cliente solo ve sus pedidos; para él, los ajenos no existen. */
    private Pedido buscarVisible(Long id, UsuarioToken usuario) {
        Pedido pedido = buscar(id);
        if (!usuario.tieneRol(ADMIN) && !pedido.getUsuarioId().equals(usuario.id())) {
            throw new RecursoNoEncontradoException("Pedido", id);
        }
        return pedido;
    }

    private Pedido buscar(Long id) {
        return pedidos.findById(id).orElseThrow(() -> new RecursoNoEncontradoException("Pedido", id));
    }
}
