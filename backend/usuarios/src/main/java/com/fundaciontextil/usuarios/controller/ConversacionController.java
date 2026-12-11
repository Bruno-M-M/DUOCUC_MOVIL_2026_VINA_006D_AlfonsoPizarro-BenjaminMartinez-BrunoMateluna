package com.fundaciontextil.usuarios.controller;

import com.fundaciontextil.usuarios.model.AbrirConversacionRequest;
import com.fundaciontextil.usuarios.model.ConversacionAbierta;
import com.fundaciontextil.usuarios.model.ConversacionResponse;
import com.fundaciontextil.usuarios.model.MensajeRequest;
import com.fundaciontextil.usuarios.model.MensajeResponse;
import com.fundaciontextil.usuarios.seguridad.Autenticacion;
import com.fundaciontextil.usuarios.service.ChatService;
import jakarta.validation.Valid;
import java.util.List;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/conversaciones")
public class ConversacionController {

    private final ChatService servicio;
    private final Autenticacion autenticacion;

    public ConversacionController(ChatService servicio, Autenticacion autenticacion) {
        this.servicio = servicio;
        this.autenticacion = autenticacion;
    }

    @PostMapping
    public ResponseEntity<ConversacionResponse> abrir(
            @RequestHeader(value = HttpHeaders.AUTHORIZATION, required = false) String autorizacion,
            @Valid @RequestBody AbrirConversacionRequest datos) {
        ConversacionAbierta abierta = servicio.abrir(datos.emprendedoraId(), autenticacion.requerir(autorizacion));
        return ResponseEntity.status(abierta.nueva() ? HttpStatus.CREATED : HttpStatus.OK).body(abierta.conversacion());
    }

    @GetMapping
    public List<ConversacionResponse> bandeja(
            @RequestHeader(value = HttpHeaders.AUTHORIZATION, required = false) String autorizacion) {
        return servicio.bandeja(autenticacion.requerir(autorizacion));
    }

    @GetMapping("/{id}/mensajes")
    public List<MensajeResponse> mensajes(
            @PathVariable Long id,
            @RequestParam(defaultValue = "0") Long despuesDe,
            @RequestHeader(value = HttpHeaders.AUTHORIZATION, required = false) String autorizacion) {
        return servicio.mensajes(id, despuesDe, autenticacion.requerir(autorizacion));
    }

    @PostMapping("/{id}/mensajes")
    @ResponseStatus(HttpStatus.CREATED)
    public MensajeResponse enviar(
            @PathVariable Long id,
            @RequestHeader(value = HttpHeaders.AUTHORIZATION, required = false) String autorizacion,
            @Valid @RequestBody MensajeRequest datos) {
        return servicio.enviar(id, datos.texto(), autenticacion.requerir(autorizacion));
    }

    @PostMapping("/{id}/leida")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void marcarLeida(
            @PathVariable Long id,
            @RequestHeader(value = HttpHeaders.AUTHORIZATION, required = false) String autorizacion) {
        servicio.marcarLeida(id, autenticacion.requerir(autorizacion));
    }
}
