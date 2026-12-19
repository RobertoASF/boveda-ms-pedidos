package cl.boveda.pedidos.service.envio;

import org.springframework.stereotype.Component;

import cl.boveda.pedidos.entity.MetodoEnvio;

@Component
public class DespachoDomicilio implements CalculoEnvio {

    public static final int COSTO = 3990;
    public static final int MINIMO_ENVIO_GRATIS = 50_000;

    @Override
    public MetodoEnvio metodo() {
        return MetodoEnvio.DESPACHO;
    }

    @Override
    public int costo(int subtotal) {
        return subtotal >= MINIMO_ENVIO_GRATIS ? 0 : COSTO;
    }

    @Override
    public boolean requiereDireccion() {
        return true;
    }
}
