package cl.boveda.pedidos.seguridad;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;
import org.springframework.security.oauth2.jwt.Jwt;

class UsuarioTokenTest {

    @Test
    void leeLosClaimsDelToken() {
        Jwt jwt = Jwt.withTokenValue("t").header("alg", "HS256")
            .subject("15").claim("nombre", "ana").claim("rol", "ADMIN").build();

        UsuarioToken usuario = UsuarioToken.desde(jwt);

        assertThat(usuario.id()).isEqualTo(15L);
        assertThat(usuario.nombre()).isEqualTo("ana");
        assertThat(usuario.tieneRol("MODERADOR", "ADMIN")).isTrue();
        assertThat(usuario.tieneRol("CLIENTE")).isFalse();
    }
}
