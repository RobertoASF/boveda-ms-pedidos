package cl.boveda.pedidos.soporte;

import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;

import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.JwtRequestPostProcessor;

public final class Tokens {

    private Tokens() {
    }

    public static JwtRequestPostProcessor como(long id, String rol) {
        return jwt()
            .jwt(token -> token.subject(String.valueOf(id)).claim("nombre", "usuario" + id).claim("rol", rol))
            .authorities(new SimpleGrantedAuthority("ROLE_" + rol));
    }
}
