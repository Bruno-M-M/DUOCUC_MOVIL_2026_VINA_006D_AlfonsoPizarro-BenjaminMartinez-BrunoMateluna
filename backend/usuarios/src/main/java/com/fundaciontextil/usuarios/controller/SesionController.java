package com.fundaciontextil.usuarios.controller;

import com.fundaciontextil.usuarios.model.SesionRequest;
import com.fundaciontextil.usuarios.model.SesionResponse;
import com.fundaciontextil.usuarios.service.UsuarioService;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class SesionController {

    private final UsuarioService servicio;

    public SesionController(UsuarioService servicio) {
        this.servicio = servicio;
    }

    @PostMapping("/sesiones")
    public SesionResponse iniciarSesion(@Valid @RequestBody SesionRequest datos) {
        return servicio.iniciarSesion(datos);
    }
}
