package cl.boveda.pedidos.cliente;

/** Forma de las respuestas de los otros microservicios de Bóveda Mítica. */
public record RespuestaRemota<T>(boolean exito, String mensaje, T datos) {
}
