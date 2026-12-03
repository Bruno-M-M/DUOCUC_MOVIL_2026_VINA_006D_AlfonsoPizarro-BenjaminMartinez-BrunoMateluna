package com.fundaciontextil.productos.model;

public enum Estado {
    PENDIENTE,
    VALIDADA,
    RECHAZADA,
    PAUSADA,
    SUSPENDIDA,
    DADA_DE_BAJA;

    public boolean bloqueaElIngreso() {
        return this == SUSPENDIDA || this == DADA_DE_BAJA;
    }
}
