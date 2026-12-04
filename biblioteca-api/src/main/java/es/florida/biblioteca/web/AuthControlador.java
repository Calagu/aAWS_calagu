package es.florida.biblioteca.web;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import es.florida.biblioteca.modelo.LoginPeticion;
import es.florida.biblioteca.modelo.RegistroPeticion;
import es.florida.biblioteca.modelo.RegistroRespuesta;
import es.florida.biblioteca.modelo.TokenRespuesta;
import es.florida.biblioteca.modelo.Usuario;
import es.florida.biblioteca.modelo.YoRespuesta;
import es.florida.biblioteca.seguridad.TokenServicio;
import es.florida.biblioteca.seguridad.UsuarioActual;
import es.florida.biblioteca.servicio.UsuarioServicio;
import jakarta.validation.Valid;

@RestController
@RequestMapping("/api/auth")
public class AuthControlador {

    private final UsuarioServicio usuarios;
    private final TokenServicio tokens;

    public AuthControlador(UsuarioServicio usuarios, TokenServicio tokens) {
        this.usuarios = usuarios;
        this.tokens = tokens;
    }

    @PostMapping("/registro")
    public ResponseEntity<RegistroRespuesta> registro(@Valid @RequestBody RegistroPeticion datos) {
        Usuario creado = usuarios.registrar(datos.email(), datos.password());
        return ResponseEntity.status(HttpStatus.CREATED).body(RegistroRespuesta.de(creado));
    }

    @PostMapping("/login")
    public TokenRespuesta login(@Valid @RequestBody LoginPeticion datos) {
        Usuario usuario = usuarios.autenticar(datos.email(), datos.password());
        return tokens.emitir(usuario);
    }

    @GetMapping("/yo")
    public YoRespuesta yo(@AuthenticationPrincipal Jwt jwt) {
        UsuarioActual actual = UsuarioActual.desde(jwt);
        return new YoRespuesta(actual.email(), actual.rol().name(), actual.socioId(),
                jwt.getClaimAsString("iss"),
                jwt.getExpiresAt() != null ? jwt.getExpiresAt().toString() : null);
    }
}
