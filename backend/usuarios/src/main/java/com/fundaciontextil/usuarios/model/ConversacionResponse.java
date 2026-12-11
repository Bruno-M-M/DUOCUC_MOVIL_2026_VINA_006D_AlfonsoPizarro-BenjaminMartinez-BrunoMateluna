package com.fundaciontextil.usuarios.model;

import java.time.Instant;

public record ConversacionResponse(
        Long id,
        Long emprendedoraId,
        String contraparte,
        boolean soyEmprendedora,
        String ultimoMensaje,
        Instant actualizadaEn,
        long noLeidos) {
}
