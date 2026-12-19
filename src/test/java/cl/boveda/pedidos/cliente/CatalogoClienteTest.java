package cl.boveda.pedidos.cliente;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.content;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.header;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withResourceNotFound;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withServerError;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withStatus;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;

import java.io.IOException;
import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.RestClient;

import cl.boveda.pedidos.comun.ReglaNegocioException;

class CatalogoClienteTest {

    private static final List<ItemSolicitado> ITEMS = List.of(new ItemSolicitado(1L, 2));

    private MockRestServiceServer servidor;
    private CatalogoCliente cliente;

    @BeforeEach
    void preparar() {
        RestClient.Builder constructor = RestClient.builder().baseUrl("http://catalogo");
        servidor = MockRestServiceServer.bindTo(constructor).build();
        cliente = new CatalogoCliente(constructor, "clave-de-prueba");
    }

    @Test
    void reservaEnviaLaClaveYDevuelveLosPrecios() {
        servidor.expect(requestTo("http://catalogo/interno/productos/reservar"))
            .andExpect(header(CatalogoCliente.CABECERA, "clave-de-prueba"))
            .andExpect(content().json("{\"items\":[{\"productoId\":1,\"cantidad\":2}]}"))
            .andRespond(withSuccess("""
                {"exito":true,"mensaje":"ok","datos":[{"productoId":1,"sku":"PE-1","nombre":"Sobre","precioUnitario":2990,"cantidad":2}]}
                """, MediaType.APPLICATION_JSON));

        List<ItemReservado> reservados = cliente.reservar(ITEMS);

        assertThat(reservados).singleElement().satisfies(item -> {
            assertThat(item.precioUnitario()).isEqualTo(2990);
            assertThat(item.nombre()).isEqualTo("Sobre");
        });
        servidor.verify();
    }

    @Test
    void sinStockPropagaElMensajeDelCatalogo() {
        servidor.expect(requestTo("http://catalogo/interno/productos/reservar"))
            .andRespond(withStatus(HttpStatus.CONFLICT).contentType(MediaType.APPLICATION_JSON)
                .body("{\"exito\":false,\"mensaje\":\"Stock insuficiente de Sobre\",\"datos\":null}"));

        assertThatThrownBy(() -> cliente.reservar(ITEMS))
            .isInstanceOfSatisfying(ReglaNegocioException.class, ex -> {
                assertThat(ex.getMessage()).isEqualTo("Stock insuficiente de Sobre");
                assertThat(ex.getEstado()).isEqualTo(HttpStatus.CONFLICT);
            });
    }

    @Test
    void unErrorInternoDelCatalogoEs502() {
        servidor.expect(requestTo("http://catalogo/interno/productos/liberar"))
            .andRespond(withServerError().contentType(MediaType.APPLICATION_JSON)
                .body("{\"exito\":false,\"mensaje\":\"falla\",\"datos\":null}"));

        assertThatThrownBy(() -> cliente.liberar(ITEMS))
            .isInstanceOfSatisfying(ReglaNegocioException.class,
                ex -> assertThat(ex.getEstado()).isEqualTo(HttpStatus.BAD_GATEWAY));
    }

    @Test
    void unErrorSinMensajeEs502() {
        servidor.expect(requestTo("http://catalogo/interno/productos/reservar"))
            .andRespond(withResourceNotFound().contentType(MediaType.APPLICATION_JSON)
                .body("{\"exito\":false,\"mensaje\":null,\"datos\":null}"));

        assertThatThrownBy(() -> cliente.reservar(ITEMS))
            .isInstanceOfSatisfying(ReglaNegocioException.class,
                ex -> assertThat(ex.getEstado()).isEqualTo(HttpStatus.BAD_GATEWAY));
    }

    @Test
    void liberaElStock() {
        servidor.expect(requestTo("http://catalogo/interno/productos/liberar"))
            .andRespond(withSuccess("{\"exito\":true,\"mensaje\":\"ok\",\"datos\":null}", MediaType.APPLICATION_JSON));

        cliente.liberar(ITEMS);

        servidor.verify();
    }

    @Test
    void siElCatalogoNoRespondeEs503() {
        servidor.expect(requestTo("http://catalogo/interno/productos/reservar"))
            .andRespond(request -> {
                throw new IOException("sin conexión");
            });

        assertThatThrownBy(() -> cliente.reservar(ITEMS))
            .isInstanceOfSatisfying(ReglaNegocioException.class,
                ex -> assertThat(ex.getEstado()).isEqualTo(HttpStatus.SERVICE_UNAVAILABLE));
    }

    @Test
    void elConstructorDeProduccionUsaLaUrl() {
        assertThat(new CatalogoCliente("http://localhost:8082", "clave")).isNotNull();
    }
}
