package es.florida.biblioteca.modelo;

/** Respuesta de POST /api/auth/registro. NUNCA incluye el hash de la contrasena. */
public record RegistroRespuesta(int id, String email, String rol, Integer socioId) {

    public static RegistroRespuesta de(Usuario usuario) {
        return new RegistroRespuesta(usuario.id(), usuario.email(), usuario.rol().name(), usuario.socioId());
    }
}
