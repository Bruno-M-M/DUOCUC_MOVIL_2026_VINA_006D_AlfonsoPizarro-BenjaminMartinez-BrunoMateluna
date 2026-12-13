package com.fundaciontextil.usuarios.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import org.hibernate.annotations.Immutable;

@Entity
@Immutable
@Table(name = "emprendedoras")
public class EmprendedoraVista {

    @Id
    private Long id;

    @Column(name = "usuario_id")
    private Long usuarioId;

    private String emprendimiento;

    protected EmprendedoraVista() {
    }

    public Long getId() {
        return id;
    }

    public Long getUsuarioId() {
        return usuarioId;
    }

    public String getEmprendimiento() {
        return emprendimiento;
    }
}
