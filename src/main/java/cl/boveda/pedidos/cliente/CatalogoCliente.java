package cl.boveda.pedidos.cliente;

import java.util.List;
import java.util.Map;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.client.ResourceAccessException;
import org.springframework.web.client.RestClient;

import cl.boveda.pedidos.comun.ReglaNegocioException;

/** Llama a los endpoints internos de ms-catalogo para reservar y devolver stock. */
@Component
public class CatalogoCliente {

    static final String CABECERA = "X-Clave-Interna";
    private static final ParameterizedTypeReference<RespuestaRemota<List<ItemReservado>>> TIPO_RESERVA =
        new ParameterizedTypeReference<>() { };
    private static final ParameterizedTypeReference<RespuestaRemota<Object>> TIPO_SIMPLE =
        new ParameterizedTypeReference<>() { };

    private final RestClient cliente;
    private final String claveInterna;

    @Autowired
    public CatalogoCliente(@Value("${servicio.catalogo-url}") String url,
                           @Value("${servicio.clave-interna}") String claveInterna) {
        this(RestClient.builder().baseUrl(url), claveInterna);
    }

    CatalogoCliente(RestClient.Builder constructor, String claveInterna) {
        this.cliente = constructor.build();
        this.claveInterna = claveInterna;
    }

    public List<ItemReservado> reservar(List<ItemSolicitado> items) {
        return enviar("/interno/productos/reservar", items, TIPO_RESERVA);
    }

    public void liberar(List<ItemSolicitado> items) {
        enviar("/interno/productos/liberar", items, TIPO_SIMPLE);
    }

    private <T> T enviar(String ruta, List<ItemSolicitado> items, ParameterizedTypeReference<RespuestaRemota<T>> tipo) {
        try {
            return cliente.post().uri(ruta)
                .header(CABECERA, claveInterna)
                .contentType(MediaType.APPLICATION_JSON)
                .body(Map.of("items", items))
                .exchange((peticion, respuesta) -> {
                    HttpStatus estado = HttpStatus.valueOf(respuesta.getStatusCode().value());
                    RespuestaRemota<T> cuerpo = respuesta.bodyTo(tipo);
                    if (estado.is2xxSuccessful() && cuerpo != null) {
                        return cuerpo.datos();
                    }
                    throw traducirError(estado, cuerpo);
                });
        } catch (ResourceAccessException ex) {
            throw new ReglaNegocioException("El catálogo no está disponible, intenta en unos minutos",
                HttpStatus.SERVICE_UNAVAILABLE);
        }
    }

    /** Los errores de negocio del catálogo (sin stock, producto inexistente) llegan tal cual al cliente. */
    private static ReglaNegocioException traducirError(HttpStatus estado, RespuestaRemota<?> cuerpo) {
        boolean errorDeNegocio = estado == HttpStatus.CONFLICT || estado == HttpStatus.NOT_FOUND
            || estado == HttpStatus.BAD_REQUEST;
        if (errorDeNegocio && cuerpo != null && cuerpo.mensaje() != null) {
            return new ReglaNegocioException(cuerpo.mensaje(), estado);
        }
        return new ReglaNegocioException("El catálogo respondió con un error inesperado", HttpStatus.BAD_GATEWAY);
    }
}
