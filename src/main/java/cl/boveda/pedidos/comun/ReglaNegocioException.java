package cl.boveda.pedidos.comun;

import org.springframework.http.HttpStatus;

/** Error de negocio con el código HTTP que debe ver el cliente. */
public class ReglaNegocioException extends RuntimeException {

    private final HttpStatus estado;

    public ReglaNegocioException(String mensaje) {
        this(mensaje, HttpStatus.BAD_REQUEST);
    }

    public ReglaNegocioException(String mensaje, HttpStatus estado) {
        super(mensaje);
        this.estado = estado;
    }

    public HttpStatus getEstado() {
        return estado;
    }
}
