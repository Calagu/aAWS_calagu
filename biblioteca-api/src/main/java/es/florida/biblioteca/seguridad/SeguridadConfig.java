package es.florida.biblioteca.seguridad;

import java.nio.charset.StandardCharsets;
import java.time.Duration;

import javax.crypto.SecretKey;
import javax.crypto.spec.SecretKeySpec;

import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.Customizer;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.oauth2.core.DelegatingOAuth2TokenValidator;
import org.springframework.security.oauth2.core.OAuth2TokenValidator;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.JwtIssuerValidator;
import org.springframework.security.oauth2.jwt.JwtTimestampValidator;
import org.springframework.security.oauth2.jwt.NimbusJwtDecoder;
import org.springframework.security.oauth2.jwt.NimbusJwtEncoder;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationConverter;
import org.springframework.security.oauth2.server.resource.authentication.JwtGrantedAuthoritiesConverter;
import org.springframework.security.web.AuthenticationEntryPoint;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.access.AccessDeniedHandler;
import org.springframework.web.servlet.HandlerExceptionResolver;

import com.nimbusds.jose.jwk.source.ImmutableSecret;

import es.florida.biblioteca.config.BibliotecaProperties;
import es.florida.biblioteca.config.JwtProperties;

/**
 * Seguridad de la API: sin sesiones, sin CSRF, autenticacion por JWT (HS256) y reglas por ruta.
 * El filtro X-Alumno (config.FiltroAlumno, orden HIGHEST_PRECEDENCE) se ejecuta ANTES que esta cadena,
 * asi que los 401 y 403 tambien llevan la cabecera.
 */
@Configuration
@EnableWebSecurity
public class SeguridadConfig {

    private static final String BIBLIOTECARIO = "BIBLIOTECARIO";

    private final HandlerExceptionResolver resolutor;

    public SeguridadConfig(@Qualifier("handlerExceptionResolver") HandlerExceptionResolver resolutor) {
        this.resolutor = resolutor;
    }

    // ---------- B2.2 · Codificador y decodificador ----------

    @Bean
    public SecretKey claveJwt(JwtProperties propiedades) {
        return new SecretKeySpec(propiedades.secreto().getBytes(StandardCharsets.UTF_8), "HmacSHA256");
    }

    @Bean
    public JwtEncoder jwtEncoder(SecretKey claveJwt) {
        return new NimbusJwtEncoder(new ImmutableSecret<>(claveJwt));   // com.nimbusds.jose.jwk.source
    }

    /** El decodificador FIJA HS256 (un token con otro algoritmo se rechaza) y valida emisor y caducidad. */
    @Bean
    public JwtDecoder jwtDecoder(SecretKey claveJwt, BibliotecaProperties propiedades) {
        NimbusJwtDecoder decodificador = NimbusJwtDecoder.withSecretKey(claveJwt)
                .macAlgorithm(MacAlgorithm.HS256)
                .build();
        OAuth2TokenValidator<Jwt> validador = new DelegatingOAuth2TokenValidator<>(
                new JwtTimestampValidator(Duration.ZERO),   // sin margen: caduca exactamente en exp
                new JwtIssuerValidator("biblioteca-" + propiedades.alumno()));
        decodificador.setJwtValidator(validador);
        return decodificador;
    }

    // ---------- B3.2 · Convertidor del claim roles a autoridades ROLE_ ----------

    private JwtAuthenticationConverter convertidorDeRoles() {
        JwtGrantedAuthoritiesConverter autoridades = new JwtGrantedAuthoritiesConverter();
        autoridades.setAuthoritiesClaimName("roles");
        autoridades.setAuthorityPrefix("ROLE_");
        JwtAuthenticationConverter convertidor = new JwtAuthenticationConverter();
        convertidor.setJwtGrantedAuthoritiesConverter(autoridades);
        return convertidor;
    }

    // ---------- B3 y B5.1 · Cadena de filtros ----------

    @Bean
    public SecurityFilterChain cadenaDeFiltros(HttpSecurity http) throws Exception {
        // 401 y 403 se delegan en ManejadorErrores: formato comun de aAWS y cabecera X-Alumno
        AuthenticationEntryPoint sinAutenticar =
                (peticion, respuesta, ex) -> resolutor.resolveException(peticion, respuesta, null, ex);
        AccessDeniedHandler sinPermiso =
                (peticion, respuesta, ex) -> resolutor.resolveException(peticion, respuesta, null, ex);

        http
            .csrf(csrf -> csrf.disable())                                // API sin cookies: no hay CSRF
            .sessionManagement(s -> s.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
            .cors(Customizer.withDefaults())
            .authorizeHttpRequests(auth -> auth
                .requestMatchers("/error").permitAll()
                // El orden importa: gana la PRIMERA regla que coincide.
                // --- Publico ---
                .requestMatchers(HttpMethod.GET, "/api/estado").permitAll()
                .requestMatchers(HttpMethod.POST, "/api/auth/registro", "/api/auth/login").permitAll()
                // Regla de la variante 1: informe mas-prestados publico
                .requestMatchers(HttpMethod.GET, "/api/informes/mas-prestados").permitAll()
                // Catalogo: lectura publica (incluye filtros y /api/autores/{id}/libros)
                .requestMatchers(HttpMethod.GET, "/api/autores", "/api/autores/**",
                        "/api/libros", "/api/libros/**").permitAll()
                // --- Cualquier usuario autenticado ---
                .requestMatchers(HttpMethod.GET, "/api/auth/yo").authenticated()
                // --- Autorizacion por objeto: la ruta solo exige token; el servicio comprueba que sea suyo ---
                .requestMatchers(HttpMethod.GET, "/api/socios/*", "/api/socios/*/prestamos").authenticated()
                .requestMatchers(HttpMethod.GET, "/api/prestamos/*").authenticated()
                .requestMatchers(HttpMethod.POST, "/api/prestamos").authenticated()
                // --- Solo bibliotecario: escritura del catalogo, gestion de socios, lista de prestamos, devolucion ---
                .requestMatchers(HttpMethod.POST, "/api/autores", "/api/libros").hasRole(BIBLIOTECARIO)
                .requestMatchers(HttpMethod.PUT, "/api/autores/*", "/api/libros/*").hasRole(BIBLIOTECARIO)
                .requestMatchers(HttpMethod.DELETE, "/api/autores/*", "/api/libros/*").hasRole(BIBLIOTECARIO)
                .requestMatchers("/api/socios", "/api/socios/**").hasRole(BIBLIOTECARIO)
                .requestMatchers(HttpMethod.GET, "/api/prestamos").hasRole(BIBLIOTECARIO)
                .requestMatchers(HttpMethod.PUT, "/api/prestamos/*/devolucion").hasRole(BIBLIOTECARIO)
                // Todo lo demas, con token
                .anyRequest().authenticated())
            .exceptionHandling(e -> e.authenticationEntryPoint(sinAutenticar).accessDeniedHandler(sinPermiso))
            .oauth2ResourceServer(rs -> rs
                .authenticationEntryPoint(sinAutenticar)
                .accessDeniedHandler(sinPermiso)
                .jwt(jwt -> jwt.jwtAuthenticationConverter(convertidorDeRoles())))
            .httpBasic(AbstractHttpConfigurer::disable)
            .formLogin(AbstractHttpConfigurer::disable);
        return http.build();
    }
}
