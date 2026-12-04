package es.florida.biblioteca.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * Cuenta del bibliotecario que la API crea al arrancar si no existe
 * (BIBLIOTECA_BIBLIOTECARIO_EMAIL y BIBLIOTECA_BIBLIOTECARIO_PASSWORD; la contrasena no tiene valor por defecto).
 */
@ConfigurationProperties(prefix = "biblioteca.bibliotecario")
public record BibliotecarioProperties(String email, String password) {

    public BibliotecarioProperties {
        if (email == null || email.isBlank()) {
            throw new IllegalArgumentException("biblioteca.bibliotecario.email es obligatorio");
        }
        if (password == null || password.isBlank()) {
            throw new IllegalArgumentException(
                    "biblioteca.bibliotecario.password es obligatorio (define BIBLIOTECA_BIBLIOTECARIO_PASSWORD)");
        }
    }
}
