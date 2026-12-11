package com.fundaciontextil.usuarios.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;

@Entity
@Table(name = "mensajes")
public class Mensaje {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "conversacion_id", nullable = false)
    private Long conversacionId;

    @Column(name = "autor_id", nullable = false)
    private Long autorId;

    @Column(nullable = false)
    private String texto;

    @Column(nullable = false)
    private boolean leido;

    @Column(name = "creado_en", nullable = false)
    private Instant creadoEn;

    protected Mensaje() {
    }

    public Mensaje(Long conversacionId, Long autorId, String texto) {
        this.conversacionId = conversacionId;
        this.autorId = autorId;
        this.texto = texto;
        this.creadoEn = Instant.now();
    }

    public Long getId() {
        return id;
    }

    public Long getConversacionId() {
        return conversacionId;
    }

    public Long getAutorId() {
        return autorId;
    }

    public String getTexto() {
        return texto;
    }

    public boolean isLeido() {
        return leido;
    }

    public Instant getCreadoEn() {
        return creadoEn;
    }
}
