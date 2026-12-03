package com.fundaciontextil.emprendedoras.model;

import jakarta.persistence.*;

@Entity
@Table(name = "productos")
public class ProductoVista {
    @Id
    private Long id;

    @Column(name = "emprendedora_id")
    private Long emprendedoraId;

    private String nombre;
    private String descripcion;
    private Integer precio;

    @Column(name = "foto_archivo")
    private String fotoArchivo;

    public Long getId() { return id; }
    public Long getEmprendedoraId() { return emprendedoraId; }
    public String getNombre() { return nombre; }
    public String getDescripcion() { return descripcion; }
    public Integer getPrecio() { return precio; }
    public String getFotoArchivo() { return fotoArchivo; }
}