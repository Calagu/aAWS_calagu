package es.florida.biblioteca.dao;

import java.util.Optional;

import es.florida.biblioteca.modelo.Rol;
import es.florida.biblioteca.modelo.Usuario;

public interface UsuarioDao {

    /** Busca por email (se compara en minusculas). */
    Optional<Usuario> buscarPorEmail(String email);

    boolean existePorSocio(int socioId);

    /** Inserta y devuelve el id generado. El hash ya viene calculado (BCrypt). */
    int insertar(String email, String passwordHash, Rol rol, Integer socioId);
}
