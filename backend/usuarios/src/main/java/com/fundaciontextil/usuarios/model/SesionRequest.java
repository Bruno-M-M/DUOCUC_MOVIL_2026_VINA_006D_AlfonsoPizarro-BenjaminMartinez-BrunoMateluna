package com.fundaciontextil.usuarios.model;

import jakarta.validation.constraints.NotBlank;

public record SesionRequest(@NotBlank String correo, @NotBlank String clave) {
}
