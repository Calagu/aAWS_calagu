package es.florida.biblioteca.config;

import java.util.Locale;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

import es.florida.biblioteca.dao.UsuarioDao;
import es.florida.biblioteca.modelo.Rol;

/** Al arrancar crea la cuenta del bibliotecario si no existe: es idempotente (al reiniciar no se duplica). */
@Component
public class BibliotecarioInicial implements ApplicationRunner {

    private static final Logger LOG = LoggerFactory.getLogger(BibliotecarioInicial.class);

    private final UsuarioDao usuarioDao;
    private final PasswordEncoder codificador;
    private final BibliotecarioProperties propiedades;

    public BibliotecarioInicial(UsuarioDao usuarioDao, PasswordEncoder codificador,
            BibliotecarioProperties propiedades) {
        this.usuarioDao = usuarioDao;
        this.codificador = codificador;
        this.propiedades = propiedades;
    }

    @Override
    public void run(ApplicationArguments argumentos) {
        String email = propiedades.email().trim().toLowerCase(Locale.ROOT);
        if (usuarioDao.buscarPorEmail(email).isPresent()) {
            LOG.info("Cuenta de bibliotecario ya existente ({}): no se crea de nuevo", email);
            return;
        }
        usuarioDao.insertar(email, codificador.encode(propiedades.password()), Rol.BIBLIOTECARIO, null);
        LOG.info("Cuenta de bibliotecario creada ({})", email);   // nunca se registra la contrasena
    }
}
