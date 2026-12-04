package es.florida.biblioteca.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

/** Datos de la cuenta inicial del bibliotecario (biblioteca.bibliotecario.*). */
@ConfigurationProperties(prefix = "biblioteca.bibliotecario")
public record BibliotecarioProperties(String email, String password) {

    public BibliotecarioProperties {
        if (email == null || email.isBlank()) {
            throw new IllegalArgumentException("Falta biblioteca.bibliotecario.email");
        }
        if (password == null || password.isBlank()) {
            throw new IllegalArgumentException(
                    "Falta la contraseña del bibliotecario (BIBLIOTECA_BIBLIOTECARIO_PASSWORD)");
        }
    }
}
