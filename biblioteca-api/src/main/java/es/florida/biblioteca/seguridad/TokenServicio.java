package es.florida.biblioteca.seguridad;

import java.time.Duration;
import java.time.Instant;
import java.util.List;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.JwsHeader;
import org.springframework.security.oauth2.jwt.JwtClaimsSet;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.JwtEncoderParameters;
import org.springframework.stereotype.Service;

import es.florida.biblioteca.config.JwtProperties;
import es.florida.biblioteca.modelo.TokenRespuesta;
import es.florida.biblioteca.modelo.Usuario;

/** Emite el JWT firmado con HS256. La duracion sale de la configuracion (variante 1: 30 minutos). */
@Service
public class TokenServicio {

    private final JwtEncoder encoder;
    private final Duration duracion;
    private final String emisor;

    public TokenServicio(JwtEncoder encoder, JwtProperties propiedades,
            @Value("${biblioteca.alumno}") String alumno) {
        this.encoder = encoder;
        this.duracion = Duration.ofMinutes(propiedades.minutos());
        this.emisor = "biblioteca-" + alumno;      // el mismo valor que la cabecera X-Alumno
    }

    public TokenRespuesta emitir(Usuario usuario) {
        Instant ahora = Instant.now();
        JwtClaimsSet.Builder claims = JwtClaimsSet.builder()
                .issuer(emisor)
                .subject(usuario.email())
                .issuedAt(ahora)
                .expiresAt(ahora.plus(duracion))
                .claim("roles", List.of(usuario.rol().name()));
        if (usuario.socioId() != null) {
            claims.claim("socioId", usuario.socioId());     // solo si el usuario tiene socio
        }
        JwsHeader cabecera = JwsHeader.with(MacAlgorithm.HS256).build();
        String token = encoder.encode(JwtEncoderParameters.from(cabecera, claims.build())).getTokenValue();
        return new TokenRespuesta(token, "Bearer", duracion.toSeconds(), usuario.rol());
    }
}
