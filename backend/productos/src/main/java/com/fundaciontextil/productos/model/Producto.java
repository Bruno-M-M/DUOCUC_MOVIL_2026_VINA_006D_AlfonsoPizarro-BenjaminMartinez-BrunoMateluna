package com.fundaciontextil.productos.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

@Entity
@Table(name = "productos")
public class Producto {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "emprendedora_id", nullable = false, updatable = false)
    private Long emprendedoraId;

    @Column(nullable = false)
    private String nombre;

    private String descripcion;

    @Column(nullable = false)
    private Integer precio;

    protected Producto() {
    }

    public Producto(Long emprendedoraId, String nombre, String descripcion, Integer precio) {
        this.emprendedoraId = emprendedoraId;
        this.nombre = nombre;
        this.descripcion = descripcion;
        this.precio = precio;
    }

    public void actualizar(String nombre, String descripcion, Integer precio) {
        this.nombre = nombre;
        this.descripcion = descripcion;
        this.precio = precio;
    }

    public Long getId() {
        return id;
    }

    public Long getEmprendedoraId() {
        return emprendedoraId;
    }

    public String getNombre() {
        return nombre;
    }

    public String getDescripcion() {
        return descripcion;
    }

    public Integer getPrecio() {
        return precio;
    }
}
