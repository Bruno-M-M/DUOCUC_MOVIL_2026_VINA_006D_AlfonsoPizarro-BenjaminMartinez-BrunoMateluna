package com.fundaciontextil.emprendedoras.model;

public record ProductoResponse(
        Long id,
        Long emprendedoraId,
        String nombre,
        String descripcion,
        Integer precio,
        String fotoArchivo
) {}