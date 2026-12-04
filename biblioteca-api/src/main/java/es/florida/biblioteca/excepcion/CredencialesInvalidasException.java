package es.florida.biblioteca.excepcion;

import org.springframework.security.core.AuthenticationException;

/** Login fallido (401). El mismo mensaje se usa si el email no existe o si la contrasena es incorrecta. */
public class CredencialesInvalidasException extends AuthenticationException {

    public CredencialesInvalidasException() {
        super("Email o contraseña incorrectos");
    }
}
