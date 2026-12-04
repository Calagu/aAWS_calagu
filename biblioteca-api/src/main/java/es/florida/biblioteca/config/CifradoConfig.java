package es.florida.biblioteca.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;

/**
 * BCrypt: hash de un solo sentido, con sal aleatoria y coste configurable (10 por defecto).
 * El resultado tiene 60 caracteres y empieza por $2a$10$. No se puede "descifrar":
 * para comprobar una contrasena se vuelve a calcular el hash con la sal guardada.
 */
@Configuration
public class CifradoConfig {

    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }
}
