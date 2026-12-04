package es.florida.biblioteca.excepcion;

/** Un usuario autenticado intenta acceder a un objeto que no es suyo (403). */
public class AccesoDenegadoException extends RuntimeException {

    public AccesoDenegadoException(String mensaje) {
        super(mensaje);
    }
}
