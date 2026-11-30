package com.fundaciontextil.usuarios.model;

import jakarta.validation.constraints.NotBlank;

public record RecuperarClaveRequest(@NotBlank String correo) {
}
