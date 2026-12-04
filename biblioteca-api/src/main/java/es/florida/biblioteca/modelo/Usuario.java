package es.florida.biblioteca.modelo;

import java.time.LocalDateTime;

/**
 * Fila de la tabla usuario. Lleva el hash de la contrasena, asi que NUNCA se devuelve
 * en una respuesta: para eso esta UsuarioRespuesta.
 * socioId es null para el bibliotecario.
 */
public record Usuario(int id, String email, String passwordHash, Rol rol, Integer socioId,
        LocalDateTime fechaAlta) {
}
