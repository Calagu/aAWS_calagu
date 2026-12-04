package es.florida.biblioteca.dao;

import java.util.Optional;

import es.florida.biblioteca.modelo.Rol;
import es.florida.biblioteca.modelo.Usuario;

public interface UsuarioDao {

    /** Busca por email sin distinguir mayusculas (el email se guarda en minusculas). */
    Optional<Usuario> buscarPorEmail(String email);

    Optional<Usuario> buscarPorId(int id);

    boolean existeParaSocio(int socioId);

    /** Inserta y devuelve el id generado. El email se guarda en minusculas. */
    int insertar(String email, String passwordHash, Rol rol, Integer socioId);
}
