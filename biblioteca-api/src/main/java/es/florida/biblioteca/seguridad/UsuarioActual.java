package es.florida.biblioteca.seguridad;

import org.springframework.security.oauth2.jwt.Jwt;

import es.florida.biblioteca.excepcion.AccesoDenegadoException;
import es.florida.biblioteca.modelo.Rol;

/**
 * Quien hace la peticion, construido a partir del token ya validado. Los servicios lo usan para la
 * autorizacion por objeto: el socioId sale SIEMPRE del token, nunca de la peticion.
 */
public record UsuarioActual(String email, Rol rol, Integer socioId) {

    public static UsuarioActual desde(Jwt jwt) {
        Rol rol = Rol.valueOf(jwt.getClaimAsStringList("roles").get(0));
        Object claimSocio = jwt.getClaim("socioId");          // llega como Long
        Integer socioId = (claimSocio instanceof Number n) ? n.intValue() : null;
        return new UsuarioActual(jwt.getSubject(), rol, socioId);
    }

    public boolean esBibliotecario() {
        return rol == Rol.BIBLIOTECARIO;
    }

    /** El bibliotecario accede a todo; un socio solo a lo suyo. Si no, AccesoDenegadoException (403). */
    public void comprobarAccesoASocio(int idSocio) {
        if (!esBibliotecario() && (socioId == null || socioId != idSocio)) {
            throw new AccesoDenegadoException("No tienes permiso para acceder a datos de otro socio");
        }
    }
}
