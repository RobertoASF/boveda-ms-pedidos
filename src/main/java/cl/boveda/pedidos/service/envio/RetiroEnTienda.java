package cl.boveda.pedidos.service.envio;

import org.springframework.stereotype.Component;

import cl.boveda.pedidos.entity.MetodoEnvio;

@Component
public class RetiroEnTienda implements CalculoEnvio {

    @Override
    public MetodoEnvio metodo() {
        return MetodoEnvio.RETIRO;
    }

    @Override
    public int costo(int subtotal) {
        return 0;
    }

    @Override
    public boolean requiereDireccion() {
        return false;
    }
}
