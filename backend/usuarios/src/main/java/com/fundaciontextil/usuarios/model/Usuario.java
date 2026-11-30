package com.fundaciontextil.usuarios.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

@Entity
@Table(name = "usuarios")
public class Usuario {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private String nombre;

    @Column(nullable = false, unique = true)
    private String correo;

    @Column(name = "rut_hash", nullable = false, unique = true)
    private String rutHash;

    @Column(name = "clave_hash", nullable = false)
    private String claveHash;

    @Column(nullable = false)
    private String sal;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private Rol rol;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private Estado estado;

    private String telefono;

    private String region;

    private String comuna;

    protected Usuario() {
    }

    public Usuario(String nombre, String correo, String rutHash, String claveHash, String sal, Rol rol, Estado estado) {
        this.nombre = nombre;
        this.correo = correo;
        this.rutHash = rutHash;
        this.claveHash = claveHash;
        this.sal = sal;
        this.rol = rol;
        this.estado = estado;
    }

    public void actualizarPerfil(String nombre, String telefono, String region, String comuna) {
        this.nombre = nombre;
        this.telefono = telefono;
        this.region = region;
        this.comuna = comuna;
    }

    public Long getId() {
        return id;
    }

    public String getNombre() {
        return nombre;
    }

    public String getCorreo() {
        return correo;
    }

    public String getRutHash() {
        return rutHash;
    }

    public String getClaveHash() {
        return claveHash;
    }

    public String getSal() {
        return sal;
    }

    public Rol getRol() {
        return rol;
    }

    public Estado getEstado() {
        return estado;
    }

    public String getTelefono() {
        return telefono;
    }

    public String getRegion() {
        return region;
    }

    public String getComuna() {
        return comuna;
    }
}
