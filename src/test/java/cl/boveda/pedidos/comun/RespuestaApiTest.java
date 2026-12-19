package cl.boveda.pedidos.comun;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;

class RespuestaApiTest {

    @Test
    void okIncluyeLosDatos() {
        RespuestaApi<String> respuesta = RespuestaApi.ok("valor");
        assertThat(respuesta.exito()).isTrue();
        assertThat(respuesta.datos()).isEqualTo("valor");
        assertThat(respuesta.fecha()).isNotNull();
    }

    @Test
    void okConMensajePersonalizado() {
        assertThat(RespuestaApi.ok("Creado", 1).mensaje()).isEqualTo("Creado");
    }

    @Test
    void errorSinDatos() {
        RespuestaApi<Void> respuesta = RespuestaApi.error("Falló");
        assertThat(respuesta.exito()).isFalse();
        assertThat(respuesta.datos()).isNull();
    }

    @Test
    void errorConDatos() {
        assertThat(RespuestaApi.error("Falló", 5).datos()).isEqualTo(5);
    }
}
