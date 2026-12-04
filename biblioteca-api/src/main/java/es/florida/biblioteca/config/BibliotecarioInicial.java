package es.florida.biblioteca.config;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

import es.florida.biblioteca.dao.UsuarioDao;
import es.florida.biblioteca.modelo.Rol;

/**
 * Al arrancar, crea la cuenta del bibliotecario si todavia no existe.
 * Es idempotente: en los siguientes arranques la encuentra y no hace nada.
 */
@Component
public class BibliotecarioInicial implements ApplicationRunner {

    private static final Logger LOG = LoggerFactory.getLogger(BibliotecarioInicial.class);

    private final UsuarioDao usuarioDao;
    private final PasswordEncoder cifrador;
    private final BibliotecarioProperties propiedades;

    public BibliotecarioInicial(UsuarioDao usuarioDao, PasswordEncoder cifrador,
            BibliotecarioProperties propiedades) {
        this.usuarioDao = usuarioDao;
        this.cifrador = cifrador;
        this.propiedades = propiedades;
    }

    @Override
    public void run(ApplicationArguments args) {
        if (usuarioDao.buscarPorEmail(propiedades.email()).isPresent()) {
            LOG.info("La cuenta del bibliotecario {} ya existe", propiedades.email());
            return;
        }
        usuarioDao.insertar(propiedades.email(), cifrador.encode(propiedades.password()),
                Rol.BIBLIOTECARIO, null);
        LOG.info("Creada la cuenta del bibliotecario {}", propiedades.email());
    }
}
