package cl.boveda.pedidos.dto;

import java.util.List;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

import cl.boveda.pedidos.entity.MetodoEnvio;

/** Datos del checkout. La dirección, comuna y región se exigen solo para despacho a domicilio. */
public record PedidoRequest(
    @NotEmpty(message = "El carrito está vacío")
    @Size(max = 30, message = "El pedido admite hasta 30 productos distintos")
    List<@Valid ItemPedidoRequest> items,

    @NotNull(message = "Elige un método de entrega")
    MetodoEnvio metodoEnvio,

    @NotBlank(message = "El destinatario es obligatorio")
    @Size(min = 3, max = 120, message = "El destinatario debe tener entre 3 y 120 caracteres")
    String destinatario,

    @NotBlank(message = "El teléfono es obligatorio")
    @Pattern(regexp = "^\\+?[0-9]{8,15}$", message = "El teléfono debe tener de 8 a 15 dígitos")
    String telefono,

    @Size(max = 200, message = "La dirección admite hasta 200 caracteres")
    String direccion,

    @Size(max = 60, message = "La comuna admite hasta 60 caracteres")
    String comuna,

    @Size(max = 60, message = "La región admite hasta 60 caracteres")
    String region,

    @Size(max = 300, message = "Las notas admiten hasta 300 caracteres")
    String notas) {
}
