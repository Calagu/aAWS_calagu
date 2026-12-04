package es.florida.biblioteca.config;

import java.nio.charset.StandardCharsets;

import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * Configuracion del token JWT (prefijo "biblioteca.jwt").
 * Variables de entorno: BIBLIOTECA_JWT_SECRETO (sin valor por defecto) y BIBLIOTECA_JWT_MINUTOS.
 * Si el secreto falta o mide menos de 32 bytes, el constructor lanza una excepcion y la API NO arranca.
 */
@ConfigurationProperties(prefix = "biblioteca.jwt")
public record JwtProperties(String secreto, int minutos) {

    public static final int MINIMO_BYTES_SECRETO = 32;   // HS256 exige una clave de 256 bits

    public JwtProperties {
        if (secreto == null || secreto.getBytes(StandardCharsets.UTF_8).length < MINIMO_BYTES_SECRETO) {
            throw new IllegalArgumentException("biblioteca.jwt.secreto es obligatorio y debe tener al menos "
                    + MINIMO_BYTES_SECRETO + " bytes (define BIBLIOTECA_JWT_SECRETO)");
        }
        if (minutos < 1) {
            throw new IllegalArgumentException("biblioteca.jwt.minutos debe ser mayor que 0");
        }
    }
}
