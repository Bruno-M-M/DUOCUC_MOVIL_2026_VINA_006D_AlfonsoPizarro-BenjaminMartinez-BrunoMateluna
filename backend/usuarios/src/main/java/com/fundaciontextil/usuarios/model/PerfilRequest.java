package com.fundaciontextil.usuarios.model;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record PerfilRequest(
        @NotBlank @Size(min = 3, max = 80) @Pattern(regexp = "^[\\p{L} '\\-]+$") String nombre,
        @Size(max = 20) @Pattern(regexp = "^\\+?[0-9 ]*$") String telefono,
        @Size(max = 60) String region,
        @Size(max = 60) String comuna) {
}
