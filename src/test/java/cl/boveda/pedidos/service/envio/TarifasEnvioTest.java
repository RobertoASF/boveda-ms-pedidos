package cl.boveda.pedidos.service.envio;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.util.List;

import org.junit.jupiter.api.Test;

import cl.boveda.pedidos.entity.MetodoEnvio;

class TarifasEnvioTest {

    @Test
    void elDespachoCobraBajoElMinimoYEsGratisSobreEl() {
        DespachoDomicilio despacho = new DespachoDomicilio();
        assertThat(despacho.costo(49_990)).isEqualTo(DespachoDomicilio.COSTO);
        assertThat(despacho.costo(50_000)).isZero();
        assertThat(despacho.requiereDireccion()).isTrue();
    }

    @Test
    void elRetiroNoCobraNiPideDireccion() {
        RetiroEnTienda retiro = new RetiroEnTienda();
        assertThat(retiro.costo(1000)).isZero();
        assertThat(retiro.requiereDireccion()).isFalse();
    }

    @Test
    void eligeLaEstrategiaPorMetodo() {
        TarifasEnvio tarifas = new TarifasEnvio(List.of(new DespachoDomicilio(), new RetiroEnTienda()));
        assertThat(tarifas.para(MetodoEnvio.DESPACHO)).isInstanceOf(DespachoDomicilio.class);
        assertThat(tarifas.para(MetodoEnvio.RETIRO)).isInstanceOf(RetiroEnTienda.class);
    }

    @Test
    void fallaSiNoHayEstrategia() {
        TarifasEnvio tarifas = new TarifasEnvio(List.of(new RetiroEnTienda()));
        assertThatThrownBy(() -> tarifas.para(MetodoEnvio.DESPACHO)).isInstanceOf(IllegalArgumentException.class);
    }
}
