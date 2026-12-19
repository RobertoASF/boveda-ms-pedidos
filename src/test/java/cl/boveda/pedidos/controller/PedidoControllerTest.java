package cl.boveda.pedidos.controller;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.List;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import cl.boveda.pedidos.comun.ReglaNegocioException;
import cl.boveda.pedidos.config.SeguridadConfig;
import cl.boveda.pedidos.dto.CambioEstadoRequest;
import cl.boveda.pedidos.dto.PedidoRequest;
import cl.boveda.pedidos.dto.ResumenResponse;
import cl.boveda.pedidos.entity.EstadoPedido;
import cl.boveda.pedidos.mapper.PedidoMapper;
import cl.boveda.pedidos.seguridad.UsuarioToken;
import cl.boveda.pedidos.service.PedidoService;
import cl.boveda.pedidos.soporte.Datos;
import cl.boveda.pedidos.soporte.Tokens;

@WebMvcTest(PedidoController.class)
@Import(SeguridadConfig.class)
@ActiveProfiles("test")
class PedidoControllerTest {

    private static final String PEDIDO = """
        {"items":[{"productoId":1,"cantidad":2}],"metodoEnvio":"DESPACHO","destinatario":"Ana Pérez",
         "telefono":"+56912345678","direccion":"Av. Libertador 1234","comuna":"Santiago","region":"Metropolitana"}
        """;

    @Autowired
    private MockMvc mvc;

    @MockitoBean
    private PedidoService servicio;

    private static UsuarioToken usuario(long id, String rol) {
        return new UsuarioToken(id, "usuario" + id, rol);
    }

    @Test
    void sinTokenNoSeCreanPedidos() throws Exception {
        mvc.perform(post("/api/pedidos").contentType(MediaType.APPLICATION_JSON).content(PEDIDO))
            .andExpect(status().isUnauthorized());
    }

    @Test
    void elClienteCreaUnPedido() throws Exception {
        when(servicio.crear(any(PedidoRequest.class), eq(usuario(10, "CLIENTE"))))
            .thenReturn(PedidoMapper.aRespuesta(Datos.pedido(1L, 10L, EstadoPedido.PENDIENTE)));

        mvc.perform(post("/api/pedidos").with(Tokens.como(10, "CLIENTE"))
                .contentType(MediaType.APPLICATION_JSON).content(PEDIDO))
            .andExpect(status().isCreated())
            .andExpect(jsonPath("$.datos.estado").value("PENDIENTE"))
            .andExpect(jsonPath("$.datos.detalles[0].subtotal").value(5980));
    }

    @Test
    void validaElCheckout() throws Exception {
        mvc.perform(post("/api/pedidos").with(Tokens.como(10, "CLIENTE")).contentType(MediaType.APPLICATION_JSON)
                .content("{\"items\":[],\"destinatario\":\"A\",\"telefono\":\"abc\"}"))
            .andExpect(status().isBadRequest())
            .andExpect(jsonPath("$.datos.items").exists())
            .andExpect(jsonPath("$.datos.metodoEnvio").exists())
            .andExpect(jsonPath("$.datos.destinatario").exists())
            .andExpect(jsonPath("$.datos.telefono").exists());
    }

    @Test
    void sinStockDevuelve409ConElMotivo() throws Exception {
        when(servicio.crear(any(PedidoRequest.class), any(UsuarioToken.class)))
            .thenThrow(new ReglaNegocioException("Stock insuficiente de Sobre", HttpStatus.CONFLICT));

        mvc.perform(post("/api/pedidos").with(Tokens.como(10, "CLIENTE"))
                .contentType(MediaType.APPLICATION_JSON).content(PEDIDO))
            .andExpect(status().isConflict())
            .andExpect(jsonPath("$.mensaje").value("Stock insuficiente de Sobre"));
    }

    @Test
    void elClienteVeSusPedidosYElDetalle() throws Exception {
        var pedido = PedidoMapper.aRespuesta(Datos.pedido(1L, 10L, EstadoPedido.PENDIENTE));
        when(servicio.misPedidos(10L)).thenReturn(List.of(pedido));
        when(servicio.obtener(1L, usuario(10, "CLIENTE"))).thenReturn(pedido);

        mvc.perform(get("/api/pedidos/mios").with(Tokens.como(10, "CLIENTE")))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.datos[0].id").value(1));
        mvc.perform(get("/api/pedidos/1").with(Tokens.como(10, "CLIENTE")))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.datos.siguientesEstados").isArray());
    }

    @Test
    void elClientePagaYCancela() throws Exception {
        var pedido = PedidoMapper.aRespuesta(Datos.pedido(1L, 10L, EstadoPedido.PAGADO));
        when(servicio.pagar(1L, usuario(10, "CLIENTE"))).thenReturn(pedido);
        when(servicio.cancelar(1L, usuario(10, "CLIENTE"))).thenReturn(pedido);

        mvc.perform(post("/api/pedidos/1/pago").with(Tokens.como(10, "CLIENTE")))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.mensaje").value("Pago aprobado"));
        mvc.perform(post("/api/pedidos/1/cancelar").with(Tokens.como(10, "CLIENTE")))
            .andExpect(status().isOk());
    }

    @Test
    void soloElAdministradorListaCambiaEstadoYVeElResumen() throws Exception {
        var pedido = PedidoMapper.aRespuesta(Datos.pedido(1L, 10L, EstadoPedido.ENVIADO));
        when(servicio.listar(EstadoPedido.PAGADO)).thenReturn(List.of(pedido));
        when(servicio.cambiarEstado(eq(1L), any(CambioEstadoRequest.class), eq(usuario(1, "ADMIN")))).thenReturn(pedido);
        when(servicio.resumen()).thenReturn(List.of(new ResumenResponse(EstadoPedido.PAGADO, 2, 9980)));

        mvc.perform(get("/api/pedidos").param("estado", "PAGADO").with(Tokens.como(1, "ADMIN")))
            .andExpect(status().isOk());
        mvc.perform(patch("/api/pedidos/1/estado").with(Tokens.como(1, "ADMIN"))
                .contentType(MediaType.APPLICATION_JSON).content("{\"estado\":\"ENVIADO\",\"comentario\":\"Courier\"}"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.datos.estado").value("ENVIADO"));
        mvc.perform(get("/api/pedidos/resumen").with(Tokens.como(1, "ADMIN")))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.datos[0].monto").value(9980));
    }

    @Test
    void unClienteNoAdministraPedidos() throws Exception {
        mvc.perform(get("/api/pedidos").with(Tokens.como(10, "CLIENTE"))).andExpect(status().isForbidden());
        mvc.perform(patch("/api/pedidos/1/estado").with(Tokens.como(10, "CLIENTE"))
                .contentType(MediaType.APPLICATION_JSON).content("{\"estado\":\"ENVIADO\"}"))
            .andExpect(status().isForbidden());
    }

    @Test
    void cambiarEstadoValidaElCuerpo() throws Exception {
        mvc.perform(patch("/api/pedidos/1/estado").with(Tokens.como(1, "ADMIN"))
                .contentType(MediaType.APPLICATION_JSON).content("{}"))
            .andExpect(status().isBadRequest())
            .andExpect(jsonPath("$.datos.estado").exists());
    }
}
