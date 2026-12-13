package com.fundaciontextil.usuarios.model;

import java.time.Instant;

public record MensajeResponse(Long id, String texto, boolean propio, boolean leido, Instant creadoEn) {

    public static MensajeResponse de(Mensaje mensaje, Long lector) {
        return new MensajeResponse(
                mensaje.getId(),
                mensaje.getTexto(),
                mensaje.getAutorId().equals(lector),
                mensaje.isLeido(),
                mensaje.getCreadoEn());
    }
}
