package cl.boveda.pedidos.comun;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import java.util.List;

import org.junit.jupiter.api.Test;
import org.springframework.core.MethodParameter;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.validation.BindingResult;
import org.springframework.validation.FieldError;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.servlet.resource.NoResourceFoundException;

class ManejadorGlobalErroresTest {

    private final ManejadorGlobalErrores manejador = new ManejadorGlobalErrores();

    @Test
    void recursoNoEncontradoDevuelve404() {
        var respuesta = manejador.noEncontrado(new RecursoNoEncontradoException("Producto", 7));
        assertThat(respuesta.getStatusCode()).isEqualTo(HttpStatus.NOT_FOUND);
        assertThat(respuesta.getBody().mensaje()).isEqualTo("Producto con id 7 no existe");
    }

    @Test
    void reglaNegocioUsaElEstadoIndicado() {
        var respuesta = manejador.reglaNegocio(new ReglaNegocioException("Duplicado", HttpStatus.CONFLICT));
        assertThat(respuesta.getStatusCode()).isEqualTo(HttpStatus.CONFLICT);
    }

    @Test
    void reglaNegocioPorDefectoEs400() {
        var respuesta = manejador.reglaNegocio(new ReglaNegocioException("Inválido"));
        assertThat(respuesta.getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);
    }

    @Test
    void validacionListaLosCamposConError() {
        BindingResult resultado = mock(BindingResult.class);
        when(resultado.getFieldErrors()).thenReturn(List.of(
            new FieldError("dto", "nombre", "es obligatorio"),
            new FieldError("dto", "nombre", "segundo mensaje"),
            new FieldError("dto", "precio", "debe ser positivo")));
        var ex = new MethodArgumentNotValidException(mock(MethodParameter.class), resultado);

        var respuesta = manejador.validacion(ex);

        assertThat(respuesta.getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);
        assertThat(respuesta.getBody().datos())
            .containsEntry("nombre", "es obligatorio")
            .containsEntry("precio", "debe ser positivo");
    }

    @Test
    void peticionMalFormadaDevuelve400() {
        assertThat(manejador.peticionMalFormada(new IllegalStateException()).getStatusCode())
            .isEqualTo(HttpStatus.BAD_REQUEST);
    }

    @Test
    void accesoDenegadoDevuelve403() {
        assertThat(manejador.accesoDenegado(new AccessDeniedException("x")).getStatusCode())
            .isEqualTo(HttpStatus.FORBIDDEN);
    }

    @Test
    void integridadDevuelve409() {
        assertThat(manejador.integridad(new DataIntegrityViolationException("x")).getStatusCode())
            .isEqualTo(HttpStatus.CONFLICT);
    }

    @Test
    void rutaInexistenteDevuelve404() {
        var ex = new NoResourceFoundException(HttpMethod.GET, "/nada", "nada");
        assertThat(manejador.rutaInexistente(ex).getStatusCode()).isEqualTo(HttpStatus.NOT_FOUND);
    }

    @Test
    void errorInesperadoDevuelve500() {
        assertThat(manejador.inesperado(new RuntimeException("x")).getStatusCode())
            .isEqualTo(HttpStatus.INTERNAL_SERVER_ERROR);
    }
}
