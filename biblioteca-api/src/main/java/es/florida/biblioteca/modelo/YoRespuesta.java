package es.florida.biblioteca.modelo;

/** Respuesta de GET /api/auth/yo: lo que dice el token de quien llama. */
public record YoRespuesta(String email, String rol, Integer socioId, String emisor, String expira) {
}
