package cl.boveda.pedidos.comun;

import java.time.Instant;

/** Envoltorio común de todas las respuestas JSON del microservicio. */
public record RespuestaApi<T>(boolean exito, String mensaje, T datos, Instant fecha) {

    public static <T> RespuestaApi<T> ok(T datos) {
        return new RespuestaApi<>(true, "Operación exitosa", datos, Instant.now());
    }

    public static <T> RespuestaApi<T> ok(String mensaje, T datos) {
        return new RespuestaApi<>(true, mensaje, datos, Instant.now());
    }

    public static <T> RespuestaApi<T> error(String mensaje, T datos) {
        return new RespuestaApi<>(false, mensaje, datos, Instant.now());
    }

    public static RespuestaApi<Void> error(String mensaje) {
        return new RespuestaApi<>(false, mensaje, null, Instant.now());
    }
}
