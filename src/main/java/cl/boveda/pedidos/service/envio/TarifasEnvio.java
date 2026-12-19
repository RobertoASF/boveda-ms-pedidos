package cl.boveda.pedidos.service.envio;

import java.util.EnumMap;
import java.util.List;
import java.util.Map;

import org.springframework.stereotype.Component;

import cl.boveda.pedidos.entity.MetodoEnvio;

/** Elige la estrategia según el método; agregar un método nuevo no toca el servicio de pedidos. */
@Component
public class TarifasEnvio {

    private final Map<MetodoEnvio, CalculoEnvio> estrategias = new EnumMap<>(MetodoEnvio.class);

    public TarifasEnvio(List<CalculoEnvio> disponibles) {
        disponibles.forEach(estrategia -> estrategias.put(estrategia.metodo(), estrategia));
    }

    public CalculoEnvio para(MetodoEnvio metodo) {
        CalculoEnvio estrategia = estrategias.get(metodo);
        if (estrategia == null) {
            throw new IllegalArgumentException("No hay tarifa para " + metodo);
        }
        return estrategia;
    }
}
