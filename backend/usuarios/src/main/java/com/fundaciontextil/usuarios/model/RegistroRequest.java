package com.fundaciontextil.usuarios.model;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record RegistroRequest(
        @NotBlank @Size(min = 3, max = 80) @Pattern(regexp = "^[\\p{L} '\\-]+$") String nombre,
        @NotBlank @Size(max = 120) String correo,
        @NotBlank @Size(max = 15) String rut,
        @NotBlank @Size(max = 100) String clave,
        @NotNull Rol rol) {
}
