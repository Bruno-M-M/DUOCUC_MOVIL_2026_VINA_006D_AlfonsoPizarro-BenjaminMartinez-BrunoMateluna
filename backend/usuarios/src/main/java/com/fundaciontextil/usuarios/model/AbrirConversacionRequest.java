package com.fundaciontextil.usuarios.model;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

public record AbrirConversacionRequest(@NotNull @Positive Long emprendedoraId) {
}
