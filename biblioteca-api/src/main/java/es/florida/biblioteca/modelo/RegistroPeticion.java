package es.florida.biblioteca.modelo;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/** Cuerpo de POST /api/auth/registro. No existe campo "rol": cualquier otro campo del JSON se ignora. */
public record RegistroPeticion(
        @NotBlank(message = "el email es obligatorio")
        @Email(message = "el email no tiene un formato válido")
        @Size(max = 160, message = "el email no puede superar los 160 caracteres")
        String email,

        @NotBlank(message = "la contraseña es obligatoria")
        @Size(max = 72, message = "la contraseña no puede superar los 72 caracteres")
        String password) {
}
