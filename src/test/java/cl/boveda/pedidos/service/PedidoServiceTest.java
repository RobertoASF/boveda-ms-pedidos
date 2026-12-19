package cl.boveda.pedidos.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;

import cl.boveda.pedidos.cliente.CatalogoCliente;
import cl.boveda.pedidos.cliente.ItemReservado;
import cl.boveda.pedidos.comun.RecursoNoEncontradoException;
import cl.boveda.pedidos.comun.ReglaNegocioException;
import cl.boveda.pedidos.dto.CambioEstadoRequest;
import cl.boveda.pedidos.dto.PedidoRequest;
import cl.boveda.pedidos.entity.EstadoPedido;
import cl.boveda.pedidos.entity.MetodoEnvio;
import cl.boveda.pedidos.entity.Pedido;
import cl.boveda.pedidos.repository.PedidoRepository;
import cl.boveda.pedidos.repository.PedidoRepository.ResumenEstado;
import cl.boveda.pedidos.service.envio.DespachoDomicilio;
import cl.boveda.pedidos.service.envio.RetiroEnTienda;
import cl.boveda.pedidos.service.envio.TarifasEnvio;
import cl.boveda.pedidos.soporte.Datos;

@ExtendWith(MockitoExtension.class)
class PedidoServiceTest {

    @Mock
    private PedidoRepository pedidos;
    @Mock
    private CatalogoCliente catalogo;

    private PedidoService servicio;

    @BeforeEach
    void preparar() {
        servicio = new PedidoService(pedidos, catalogo,
            new TarifasEnvio(List.of(new DespachoDomicilio(), new RetiroEnTienda())));
    }

    private void catalogoReserva(ItemReservado... items) {
        when(catalogo.reservar(anyList())).thenReturn(List.of(items));
    }

    private void guardarConId() {
        when(pedidos.saveAndFlush(any(Pedido.class))).thenAnswer(inv -> {
            Pedido pedido = inv.getArgument(0);
            pedido.setId(100L);
            return pedido;
        });
    }

    @Test
    void creaUnPedidoConDespachoUsandoLosPreciosDelCatalogo() {
        catalogoReserva(new ItemReservado(1L, "PE-1", "Sobre", 2990, 2), new ItemReservado(2L, "PE-2", "Mazo", 12990, 1));
        guardarConId();

        var pedido = servicio.crear(Datos.despacho(), Datos.CLIENTE);

        assertThat(pedido.subtotal()).isEqualTo(18970);
        assertThat(pedido.costoEnvio()).isEqualTo(DespachoDomicilio.COSTO);
        assertThat(pedido.total()).isEqualTo(18970 + DespachoDomicilio.COSTO);
        assertThat(pedido.estado()).isEqualTo(EstadoPedido.PENDIENTE);
        assertThat(pedido.direccion()).isEqualTo("Av. Libertador 1234");
        assertThat(pedido.notas()).isNull();
        assertThat(pedido.detalles()).hasSize(2);
        assertThat(pedido.historial()).singleElement().satisfies(h -> assertThat(h.autor()).isEqualTo("cliente"));
    }

    @Test
    void elDespachoEsGratisSobreElMinimo() {
        catalogoReserva(new ItemReservado(1L, "PE-1", "Display", 64990, 1));
        guardarConId();

        assertThat(servicio.crear(Datos.despacho(), Datos.CLIENTE).costoEnvio()).isZero();
    }

    @Test
    void elRetiroNoGuardaDireccion() {
        catalogoReserva(new ItemReservado(1L, "PE-1", "Sobre", 2990, 1));
        guardarConId();

        var pedido = servicio.crear(Datos.retiro(), Datos.CLIENTE);

        assertThat(pedido.metodoEnvio()).isEqualTo(MetodoEnvio.RETIRO);
        assertThat(pedido.direccion()).isNull();
        assertThat(pedido.notas()).isEqualTo("Retiro el sábado");
    }

    @Test
    void elDespachoExigeDireccionCompleta() {
        PedidoRequest sinComuna = new PedidoRequest(Datos.despacho().items(), MetodoEnvio.DESPACHO,
            "Ana", "+56912345678", "Calle 1", " ", "RM", null);

        assertThatThrownBy(() -> servicio.crear(sinComuna, Datos.CLIENTE))
            .isInstanceOf(ReglaNegocioException.class)
            .hasMessageContaining("dirección, comuna y región");
        verify(catalogo, never()).reservar(anyList());
    }

    @Test
    void siFallaElGuardadoDevuelveElStock() {
        catalogoReserva(new ItemReservado(1L, "PE-1", "Sobre", 2990, 1));
        when(pedidos.saveAndFlush(any(Pedido.class))).thenThrow(new IllegalStateException("base caída"));

        assertThatThrownBy(() -> servicio.crear(Datos.retiro(), Datos.CLIENTE)).isInstanceOf(IllegalStateException.class);
        verify(catalogo).liberar(anyList());
    }

    @Test
    void siTambienFallaLaDevolucionSeRegistraYSeMantieneElErrorOriginal() {
        catalogoReserva(new ItemReservado(1L, "PE-1", "Sobre", 2990, 1));
        when(pedidos.saveAndFlush(any(Pedido.class))).thenThrow(new IllegalStateException("base caída"));
        doThrow(new ReglaNegocioException("catálogo caído", HttpStatus.SERVICE_UNAVAILABLE)).when(catalogo).liberar(anyList());

        assertThatThrownBy(() -> servicio.crear(Datos.retiro(), Datos.CLIENTE)).hasMessage("base caída");
    }

    @Test
    void listaLosPedidosDelCliente() {
        when(pedidos.findByUsuarioIdOrderByIdDesc(10L)).thenReturn(List.of(Datos.pedido(1L, 10L, EstadoPedido.PENDIENTE)));
        assertThat(servicio.misPedidos(10L)).hasSize(1);
    }

    @Test
    void elClienteVeSuPedidoPeroNoElAjeno() {
        when(pedidos.findById(1L)).thenReturn(Optional.of(Datos.pedido(1L, 10L, EstadoPedido.PENDIENTE)));

        assertThat(servicio.obtener(1L, Datos.CLIENTE).id()).isEqualTo(1L);
        assertThatThrownBy(() -> servicio.obtener(1L, Datos.OTRO_CLIENTE)).isInstanceOf(RecursoNoEncontradoException.class);
        assertThat(servicio.obtener(1L, Datos.ADMIN).id()).isEqualTo(1L);
    }

    @Test
    void obtenerFallaSiNoExiste() {
        when(pedidos.findById(9L)).thenReturn(Optional.empty());
        assertThatThrownBy(() -> servicio.obtener(9L, Datos.ADMIN)).isInstanceOf(RecursoNoEncontradoException.class);
    }

    @Test
    void elPagoSimuladoEmiteComprobante() {
        when(pedidos.findById(1L)).thenReturn(Optional.of(Datos.pedido(1L, 10L, EstadoPedido.PENDIENTE)));

        var pagado = servicio.pagar(1L, Datos.CLIENTE);

        assertThat(pagado.estado()).isEqualTo(EstadoPedido.PAGADO);
        assertThat(pagado.codigoPago()).matches("BM-000001-[A-Z2-9]{4}");
        assertThat(pagado.fechaPago()).isNotNull();
    }

    @Test
    void noSePagaDosVeces() {
        when(pedidos.findById(1L)).thenReturn(Optional.of(Datos.pedido(1L, 10L, EstadoPedido.PAGADO)));

        assertThatThrownBy(() -> servicio.pagar(1L, Datos.CLIENTE))
            .isInstanceOfSatisfying(ReglaNegocioException.class,
                ex -> assertThat(ex.getEstado()).isEqualTo(HttpStatus.CONFLICT));
    }

    @Test
    void elAdministradorNoPagaPorElCliente() {
        when(pedidos.findById(1L)).thenReturn(Optional.of(Datos.pedido(1L, 10L, EstadoPedido.PENDIENTE)));

        assertThatThrownBy(() -> servicio.pagar(1L, Datos.ADMIN))
            .isInstanceOfSatisfying(ReglaNegocioException.class,
                ex -> assertThat(ex.getEstado()).isEqualTo(HttpStatus.FORBIDDEN));
    }

    @Test
    void elClienteCancelaUnPedidoPendienteYSeDevuelveElStock() {
        when(pedidos.findById(1L)).thenReturn(Optional.of(Datos.pedido(1L, 10L, EstadoPedido.PENDIENTE)));

        var cancelado = servicio.cancelar(1L, Datos.CLIENTE);

        assertThat(cancelado.estado()).isEqualTo(EstadoPedido.CANCELADO);
        verify(catalogo).liberar(anyList());
    }

    @Test
    void elClienteNoCancelaUnPedidoPagado() {
        when(pedidos.findById(1L)).thenReturn(Optional.of(Datos.pedido(1L, 10L, EstadoPedido.PAGADO)));

        assertThatThrownBy(() -> servicio.cancelar(1L, Datos.CLIENTE)).hasMessageContaining("pendientes");
        verify(catalogo, never()).liberar(anyList());
    }

    @Test
    void elAdministradorCancelaUnPedidoPagado() {
        when(pedidos.findById(1L)).thenReturn(Optional.of(Datos.pedido(1L, 10L, EstadoPedido.PAGADO)));

        assertThat(servicio.cancelar(1L, Datos.ADMIN).historial()).last()
            .satisfies(h -> assertThat(h.comentario()).isEqualTo("Cancelado por administración"));
    }

    @Test
    void elAdministradorListaYFiltraPorEstado() {
        when(pedidos.findAllByOrderByIdDesc()).thenReturn(List.of(Datos.pedido(1L, 10L, EstadoPedido.PENDIENTE)));
        when(pedidos.findByEstadoOrderByIdDesc(EstadoPedido.PAGADO)).thenReturn(List.of());

        assertThat(servicio.listar(null)).hasSize(1);
        assertThat(servicio.listar(EstadoPedido.PAGADO)).isEmpty();
    }

    @Test
    void elAdministradorAvanzaElEstado() {
        when(pedidos.findById(1L)).thenReturn(Optional.of(Datos.pedido(1L, 10L, EstadoPedido.PAGADO)));

        var enviado = servicio.cambiarEstado(1L, new CambioEstadoRequest(EstadoPedido.ENVIADO, " Despachado por courier "), Datos.ADMIN);

        assertThat(enviado.estado()).isEqualTo(EstadoPedido.ENVIADO);
        assertThat(enviado.historial()).last().satisfies(h -> {
            assertThat(h.autor()).isEqualTo("admin");
            assertThat(h.comentario()).isEqualTo("Despachado por courier");
        });
    }

    @Test
    void elAdministradorPuedeMarcarPagadoManualmente() {
        when(pedidos.findById(1L)).thenReturn(Optional.of(Datos.pedido(1L, 10L, EstadoPedido.PENDIENTE)));

        assertThat(servicio.cambiarEstado(1L, new CambioEstadoRequest(EstadoPedido.PAGADO, null), Datos.ADMIN).codigoPago())
            .startsWith("BM-000001-");
    }

    @Test
    void elAdministradorCancelaDesdeElCambioDeEstado() {
        when(pedidos.findById(1L)).thenReturn(Optional.of(Datos.pedido(1L, 10L, EstadoPedido.PENDIENTE)));

        assertThat(servicio.cambiarEstado(1L, new CambioEstadoRequest(EstadoPedido.CANCELADO, "Sin stock físico"), Datos.ADMIN)
            .estado()).isEqualTo(EstadoPedido.CANCELADO);
        verify(catalogo).liberar(anyList());
    }

    @Test
    void rechazaTransicionesInvalidas() {
        when(pedidos.findById(1L)).thenReturn(Optional.of(Datos.pedido(1L, 10L, EstadoPedido.ENTREGADO)));

        assertThatThrownBy(() -> servicio.cambiarEstado(1L, new CambioEstadoRequest(EstadoPedido.PAGADO, null), Datos.ADMIN))
            .hasMessageContaining("No se puede pasar");
        assertThatThrownBy(() -> servicio.cambiarEstado(1L, new CambioEstadoRequest(EstadoPedido.CANCELADO, null), Datos.ADMIN))
            .hasMessageContaining("No se puede pasar");
        verify(catalogo, never()).liberar(anyList());
    }

    @Test
    void resumeLosPedidosPorEstado() {
        ResumenEstado fila = new ResumenEstado() {
            public EstadoPedido getEstado() {
                return EstadoPedido.PAGADO;
            }

            public Long getCantidad() {
                return 3L;
            }

            public Long getMonto() {
                return 45000L;
            }
        };
        when(pedidos.resumenPorEstado()).thenReturn(List.of(fila));

        assertThat(servicio.resumen()).singleElement().satisfies(r -> {
            assertThat(r.cantidad()).isEqualTo(3);
            assertThat(r.monto()).isEqualTo(45000);
        });
    }
}
