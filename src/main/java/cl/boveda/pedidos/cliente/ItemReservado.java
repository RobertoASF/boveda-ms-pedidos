package cl.boveda.pedidos.cliente;

public record ItemReservado(Long productoId, String sku, String nombre, Integer precioUnitario, Integer cantidad) {
}
