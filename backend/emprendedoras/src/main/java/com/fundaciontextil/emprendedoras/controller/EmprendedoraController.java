package com.fundaciontextil.emprendedoras.controller;

import com.fundaciontextil.emprendedoras.model.*;
import com.fundaciontextil.emprendedoras.seguridad.Autenticacion;
import com.fundaciontextil.emprendedoras.seguridad.UsuarioAutenticado;
import com.fundaciontextil.emprendedoras.service.EmprendedoraService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/emprendedoras")
public class EmprendedoraController {

    private final EmprendedoraService servicio;
    private final Autenticacion autenticacion;

    public EmprendedoraController(EmprendedoraService servicio, Autenticacion autenticacion) {
        this.servicio = servicio;
        this.autenticacion = autenticacion;
    }

    @GetMapping
    public List<EmprendedoraResponse> listar(
            @RequestParam(required = false) String region,
            @RequestParam(required = false) String comuna,
            @RequestParam(required = false) String servicio
    ) {
        return this.servicio.listar(region, comuna, servicio);
    }

    @GetMapping("/{id}")
    public EmprendedoraResponse obtenerPorId(@PathVariable Long id) {
        return servicio.obtenerPorId(id);
    }

    @GetMapping("/{id}/productos")
    public List<ProductoResponse> listarProductos(@PathVariable Long id) {
        return servicio.listarProductos(id);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public EmprendedoraResponse crearSolicitud(
            @RequestHeader(value = "Authorization", required = false) String authHeader,
            @Valid @RequestBody SolicitudEmprendedoraRequest request
    ) {
        UsuarioAutenticado usuario = autenticacion.requerir(authHeader);
        return servicio.crearSolicitud(usuario, request);
    }
}