package es.florida.biblioteca.servicio;

import java.nio.charset.StandardCharsets;
import java.util.Locale;
import java.util.Optional;

import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import es.florida.biblioteca.dao.SocioDao;
import es.florida.biblioteca.dao.UsuarioDao;
import es.florida.biblioteca.excepcion.ConflictoException;
import es.florida.biblioteca.excepcion.CredencialesInvalidasException;
import es.florida.biblioteca.excepcion.DatosInvalidosException;
import es.florida.biblioteca.modelo.Rol;
import es.florida.biblioteca.modelo.Socio;
import es.florida.biblioteca.modelo.Usuario;

@Service
public class UsuarioServicio {

    /** BCrypt solo usa los primeros 72 bytes de la contrasena. */
    private static final int MAXIMO_BYTES = 72;

    private final UsuarioDao usuarioDao;
    private final SocioDao socioDao;
    private final PasswordEncoder codificador;
    /** Hash de una contrasena inventada: se compara contra el cuando el email no existe (mismo coste). */
    private final String hashFicticio;

    public UsuarioServicio(UsuarioDao usuarioDao, SocioDao socioDao, PasswordEncoder codificador) {
        this.usuarioDao = usuarioDao;
        this.socioDao = socioDao;
        this.codificador = codificador;
        this.hashFicticio = codificador.encode("contraseña-ficticia-1");
    }

    /**
     * Politica de la variante 1: al menos 8 caracteres y algun digito.
     * (Ademas, como maximo 72 bytes por el limite de BCrypt.)
     */
    static void validarPolitica(String password) {
        if (password.length() < 8) {
            throw new DatosInvalidosException("La contraseña debe tener al menos 8 caracteres");
        }
        if (password.chars().noneMatch(Character::isDigit)) {
            throw new DatosInvalidosException("La contraseña debe contener al menos un dígito");
        }
        if (password.getBytes(StandardCharsets.UTF_8).length > MAXIMO_BYTES) {
            throw new DatosInvalidosException("La contraseña no puede superar los 72 bytes");
        }
    }

    /** Crea la cuenta del socio cuyo email coincide. El rol es SIEMPRE SOCIO. */
    @Transactional
    public Usuario registrar(String email, String password) {
        String correo = email.trim().toLowerCase(Locale.ROOT);
        validarPolitica(password);
        Socio socio = socioDao.buscarPorEmail(correo)
                .orElseThrow(() -> new DatosInvalidosException(
                        "El email no corresponde a ningún socio de la biblioteca"));
        if (usuarioDao.existePorSocio(socio.id()) || usuarioDao.buscarPorEmail(correo).isPresent()) {
            throw new ConflictoException("Este socio ya tiene una cuenta");
        }
        usuarioDao.insertar(correo, codificador.encode(password), Rol.SOCIO, socio.id());
        return usuarioDao.buscarPorEmail(correo).orElseThrow();
    }

    /**
     * Comprueba las credenciales sin enumeracion de usuarios: el mismo error y el mismo trabajo
     * (una comparacion BCrypt) tanto si el email no existe como si la contrasena es incorrecta.
     */
    public Usuario autenticar(String email, String password) {
        Optional<Usuario> usuario = usuarioDao.buscarPorEmail(email);
        String hash = usuario.map(Usuario::passwordHash).orElse(hashFicticio);
        boolean demasiadoLarga = password.getBytes(StandardCharsets.UTF_8).length > MAXIMO_BYTES;
        boolean coincide = !demasiadoLarga && codificador.matches(password, hash);
        if (usuario.isEmpty() || !coincide) {
            throw new CredencialesInvalidasException();
        }
        return usuario.get();
    }
}
