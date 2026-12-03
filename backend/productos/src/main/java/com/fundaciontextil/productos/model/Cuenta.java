package com.fundaciontextil.productos.model;

import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import org.hibernate.annotations.Immutable;

/** Vista de solo lectura de la tabla usuarios: este servicio solo consulta el rol y el estado. */
@Entity
@Immutable
@Table(name = "usuarios")
public class Cuenta {

    @Id
    private Long id;

    @Enumerated(EnumType.STRING)
    private Rol rol;

    @Enumerated(EnumType.STRING)
    private Estado estado;

    protected Cuenta() {
    }

    public Long getId() {
        return id;
    }

    public Rol getRol() {
        return rol;
    }

    public Estado getEstado() {
        return estado;
    }

    public boolean esEmprendedoraValidada() {
        return rol == Rol.EMPRENDEDORA && estado == Estado.VALIDADA;
    }
}
