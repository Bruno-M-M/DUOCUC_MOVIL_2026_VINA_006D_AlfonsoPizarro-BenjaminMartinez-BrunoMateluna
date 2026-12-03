package com.fundaciontextil.productos.controller;

import com.fundaciontextil.productos.model.ProductoRequest;
import com.fundaciontextil.productos.model.ProductoResponse;
import com.fundaciontextil.productos.seguridad.Autenticacion;
import com.fundaciontextil.productos.service.ProductoService;
import jakarta.validation.Valid;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.DeleteMapping;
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
@RequestMapping("/productos")
public class ProductoController {

    private final ProductoService servicio;
    private final Autenticacion autenticacion;

    public ProductoController(ProductoService servicio, Autenticacion autenticacion) {
        this.servicio = servicio;
        this.autenticacion = autenticacion;
    }

    @GetMapping("/{id}")
    public ProductoResponse obtener(@PathVariable Long id) {
        return servicio.obtener(id);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public ProductoResponse crear(
            @RequestHeader(value = HttpHeaders.AUTHORIZATION, required = false) String autorizacion,
            @Valid @RequestBody ProductoRequest datos) {
        return servicio.crear(autenticacion.requerir(autorizacion), datos);
    }

    @PutMapping("/{id}")
    public ProductoResponse actualizar(
            @PathVariable Long id,
            @RequestHeader(value = HttpHeaders.AUTHORIZATION, required = false) String autorizacion,
            @Valid @RequestBody ProductoRequest datos) {
        return servicio.actualizar(id, autenticacion.requerir(autorizacion), datos);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void eliminar(
            @PathVariable Long id,
            @RequestHeader(value = HttpHeaders.AUTHORIZATION, required = false) String autorizacion) {
        servicio.eliminar(id, autenticacion.requerir(autorizacion));
    }
}
