package com.fundaciontextil.emprendedoras.model;

import jakarta.persistence.*;

@Entity
@Table(name = "usuarios")
public class UsuarioVista {
    @Id
    private Long id;
    private String nombre;
    private String estado;

    public Long getId() { return id; }
    public String getNombre() { return nombre; }
    public String getEstado() { return estado; }
}