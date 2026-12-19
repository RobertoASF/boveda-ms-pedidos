package cl.boveda.pedidos;

import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;

@SpringBootTest
@ActiveProfiles("test")
class AplicacionTests {

    @Test
    void cargaElContexto() {
        // Falla si algún bean o la configuración de seguridad no se puede construir
    }
}
