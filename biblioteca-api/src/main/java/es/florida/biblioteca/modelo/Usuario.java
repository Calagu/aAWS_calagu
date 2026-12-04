package es.florida.biblioteca.modelo;

import java.time.LocalDateTime;

/**
 * Cuenta de acceso a la API. El email se guarda siempre en minusculas y la contrasena
 * solo como hash BCrypt (60 caracteres). socioId es null para el bibliotecario.
 */
public record Usuario(int id, String email, String passwordHash, Rol rol, Integer socioId,
        LocalDateTime fechaAlta) {
}
