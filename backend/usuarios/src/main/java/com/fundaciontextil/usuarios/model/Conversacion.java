package com.fundaciontextil.usuarios.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;

@Entity
@Table(name = "conversaciones")
public class Conversacion {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "cliente_id", nullable = false)
    private Long clienteId;

    @Column(name = "emprendedora_id", nullable = false)
    private Long emprendedoraId;

    @Column(name = "creado_en", nullable = false)
    private Instant creadoEn;

    protected Conversacion() {
    }

    public Conversacion(Long clienteId, Long emprendedoraId) {
        this.clienteId = clienteId;
        this.emprendedoraId = emprendedoraId;
        this.creadoEn = Instant.now();
    }

    public Long getId() {
        return id;
    }

    public Long getClienteId() {
        return clienteId;
    }

    public Long getEmprendedoraId() {
        return emprendedoraId;
    }

    public Instant getCreadoEn() {
        return creadoEn;
    }
}
