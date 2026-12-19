package cl.boveda.pedidos.config;

import java.io.IOException;
import java.nio.charset.StandardCharsets;

import javax.crypto.SecretKey;
import javax.crypto.spec.SecretKeySpec;

import jakarta.servlet.http.HttpServletResponse;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.oauth2.jwt.NimbusJwtDecoder;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationConverter;
import org.springframework.security.oauth2.server.resource.authentication.JwtGrantedAuthoritiesConverter;
import org.springframework.security.web.SecurityFilterChain;

/**
 * Valida el JWT HS256 que emite ms-usuarios. El claim "rol" se convierte en ROLE_x
 * para usar @PreAuthorize("hasRole('ADMIN')") en los controladores.
 */
@Configuration
@EnableWebSecurity
@EnableMethodSecurity
public class SeguridadConfig {

    private static final String[] RUTAS_TECNICAS = {
        "/actuator/health/**", "/v3/api-docs/**", "/swagger-ui/**", "/swagger-ui.html"
    };

    @Value("${seguridad.jwt.secreto}")
    private String secreto;

    @Value("${seguridad.rutas-publicas:}")
    private String[] rutasPublicas;

    @Value("${seguridad.rutas-publicas-get:}")
    private String[] rutasPublicasGet;

    @Bean
    public SecurityFilterChain cadenaSeguridad(HttpSecurity http) throws Exception {
        http.csrf(csrf -> csrf.disable())
            .sessionManagement(sesion -> sesion.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
            .authorizeHttpRequests(reglas -> {
                reglas.requestMatchers(RUTAS_TECNICAS).permitAll();
                if (rutasPublicas.length > 0) {
                    reglas.requestMatchers(rutasPublicas).permitAll();
                }
                if (rutasPublicasGet.length > 0) {
                    reglas.requestMatchers(HttpMethod.GET, rutasPublicasGet).permitAll();
                }
                reglas.anyRequest().authenticated();
            })
            .oauth2ResourceServer(recurso -> recurso
                .jwt(jwt -> jwt.jwtAuthenticationConverter(convertidorRoles()))
                .authenticationEntryPoint((peticion, respuesta, ex) -> escribirError(respuesta, 401, "Debes iniciar sesión")))
            .exceptionHandling(errores -> errores
                .authenticationEntryPoint((peticion, respuesta, ex) -> escribirError(respuesta, 401, "Debes iniciar sesión"))
                .accessDeniedHandler((peticion, respuesta, ex) -> escribirError(respuesta, 403, "No tienes permiso para esta acción")));
        return http.build();
    }

    @Bean
    public JwtDecoder jwtDecoder() {
        return NimbusJwtDecoder.withSecretKey(claveSecreta()).macAlgorithm(MacAlgorithm.HS256).build();
    }

    @Bean
    public SecretKey claveSecreta() {
        return new SecretKeySpec(secreto.getBytes(StandardCharsets.UTF_8), "HmacSHA256");
    }

    private JwtAuthenticationConverter convertidorRoles() {
        JwtGrantedAuthoritiesConverter roles = new JwtGrantedAuthoritiesConverter();
        roles.setAuthoritiesClaimName("rol");
        roles.setAuthorityPrefix("ROLE_");
        JwtAuthenticationConverter convertidor = new JwtAuthenticationConverter();
        convertidor.setJwtGrantedAuthoritiesConverter(roles);
        return convertidor;
    }

    private static void escribirError(HttpServletResponse respuesta, int estado, String mensaje) throws IOException {
        respuesta.setStatus(estado);
        respuesta.setContentType("application/json;charset=UTF-8");
        respuesta.getWriter().write("{\"exito\":false,\"mensaje\":\"" + mensaje + "\",\"datos\":null}");
    }
}
