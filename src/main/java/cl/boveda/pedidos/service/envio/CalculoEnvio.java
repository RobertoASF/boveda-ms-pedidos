package cl.boveda.pedidos.service.envio;

import cl.boveda.pedidos.entity.MetodoEnvio;

/** Estrategia de costo de envío; cada método de entrega aporta su propia regla. */
public interface CalculoEnvio {

    MetodoEnvio metodo();

    int costo(int subtotal);

    /** Indica si el método necesita dirección de despacho. */
    boolean requiereDireccion();
}
