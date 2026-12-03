package com.fundaciontextil.usuarios.controller;

import com.fundaciontextil.usuarios.model.PerfilRequest;
import com.fundaciontextil.usuarios.model.RecuperarClaveRequest;
import com.fundaciontextil.usuarios.model.RegistroRequest;
import com.fundaciontextil.usuarios.model.SesionResponse;
import com.fundaciontextil.usuarios.model.UsuarioResponse;
import com.fundaciontextil.usuarios.seguridad.Autenticacion;
import com.fundaciontextil.usuarios.service.UsuarioService;
import jakarta.validation.Valid;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/usuarios")
public class UsuarioController {

    private final UsuarioService servicio;
    private final Autenticacion autenticacion;

    public UsuarioController(UsuarioService servicio, Autenticacion autenticacion) {
        this.servicio = servicio;
        this.autenticacion = autenticacion;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public SesionResponse registrar(@Valid @RequestBody RegistroRequest datos) {
        return servicio.registrar(datos);
    }

    @GetMapping("/{id}")
    public UsuarioResponse obtener(
            @PathVariable Long id,
            @RequestHeader(value = HttpHeaders.AUTHORIZATION, required = false) String autorizacion) {
        return servicio.obtener(id, autenticacion.requerir(autorizacion));
    }

    @PutMapping("/{id}")
    public UsuarioResponse actualizarPerfil(
            @PathVariable Long id,
            @RequestHeader(value = HttpHeaders.AUTHORIZATION, required = false) String autorizacion,
            @Valid @RequestBody PerfilRequest datos) {
        return servicio.actualizarPerfil(id, autenticacion.requerir(autorizacion), datos);
    }

    @PostMapping("/recuperar-clave")
    @ResponseStatus(HttpStatus.ACCEPTED)
    public void recuperarClave(@Valid @RequestBody RecuperarClaveRequest datos) {
        servicio.recuperarClave(datos);
    }
}
