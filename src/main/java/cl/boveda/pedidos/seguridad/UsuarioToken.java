package cl.boveda.pedidos.seguridad;

import java.util.Arrays;

import org.springframework.security.oauth2.jwt.Jwt;

/** Datos del usuario que viajan en el JWT emitido por ms-usuarios. */
public record UsuarioToken(Long id, String nombre, String rol) {

    public static UsuarioToken desde(Jwt jwt) {
        return new UsuarioToken(Long.valueOf(jwt.getSubject()), jwt.getClaimAsString("nombre"), jwt.getClaimAsString("rol"));
    }

    public boolean tieneRol(String... roles) {
        return Arrays.asList(roles).contains(rol);
    }
}
