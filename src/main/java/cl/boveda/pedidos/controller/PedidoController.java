package cl.boveda.pedidos.controller;

import java.util.List;

import jakarta.validation.Valid;

import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import cl.boveda.pedidos.comun.RespuestaApi;
import cl.boveda.pedidos.dto.CambioEstadoRequest;
import cl.boveda.pedidos.dto.PedidoRequest;
import cl.boveda.pedidos.dto.PedidoResponse;
import cl.boveda.pedidos.dto.ResumenResponse;
import cl.boveda.pedidos.entity.EstadoPedido;
import cl.boveda.pedidos.seguridad.UsuarioToken;
import cl.boveda.pedidos.service.PedidoService;

@RestController
@RequestMapping("/api/pedidos")
public class PedidoController {

    private final PedidoService servicio;

    public PedidoController(PedidoService servicio) {
        this.servicio = servicio;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public RespuestaApi<PedidoResponse> crear(@AuthenticationPrincipal Jwt jwt, @Valid @RequestBody PedidoRequest datos) {
        return RespuestaApi.ok("Pedido creado", servicio.crear(datos, UsuarioToken.desde(jwt)));
    }

    @GetMapping("/mios")
    public RespuestaApi<List<PedidoResponse>> misPedidos(@AuthenticationPrincipal Jwt jwt) {
        return RespuestaApi.ok(servicio.misPedidos(UsuarioToken.desde(jwt).id()));
    }

    @GetMapping("/{id}")
    public RespuestaApi<PedidoResponse> obtener(@AuthenticationPrincipal Jwt jwt, @PathVariable Long id) {
        return RespuestaApi.ok(servicio.obtener(id, UsuarioToken.desde(jwt)));
    }

    @PostMapping("/{id}/pago")
    public RespuestaApi<PedidoResponse> pagar(@AuthenticationPrincipal Jwt jwt, @PathVariable Long id) {
        return RespuestaApi.ok("Pago aprobado", servicio.pagar(id, UsuarioToken.desde(jwt)));
    }

    @PostMapping("/{id}/cancelar")
    public RespuestaApi<PedidoResponse> cancelar(@AuthenticationPrincipal Jwt jwt, @PathVariable Long id) {
        return RespuestaApi.ok("Pedido cancelado", servicio.cancelar(id, UsuarioToken.desde(jwt)));
    }

    @GetMapping
    @PreAuthorize("hasRole('ADMIN')")
    public RespuestaApi<List<PedidoResponse>> listar(@RequestParam(required = false) EstadoPedido estado) {
        return RespuestaApi.ok(servicio.listar(estado));
    }

    @PatchMapping("/{id}/estado")
    @PreAuthorize("hasRole('ADMIN')")
    public RespuestaApi<PedidoResponse> cambiarEstado(@AuthenticationPrincipal Jwt jwt, @PathVariable Long id,
                                                      @Valid @RequestBody CambioEstadoRequest datos) {
        return RespuestaApi.ok("Estado actualizado", servicio.cambiarEstado(id, datos, UsuarioToken.desde(jwt)));
    }

    @GetMapping("/resumen")
    @PreAuthorize("hasRole('ADMIN')")
    public RespuestaApi<List<ResumenResponse>> resumen() {
        return RespuestaApi.ok(servicio.resumen());
    }
}
