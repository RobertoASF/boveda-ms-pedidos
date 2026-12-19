package cl.boveda.pedidos.dto;

public record DetalleResponse(Long productoId, String sku, String nombreProducto, Integer precioUnitario,
                              Integer cantidad, Integer subtotal) {
}
