package com.fundaciontextil.usuarios.service;

import com.fundaciontextil.usuarios.error.ApiException;
import com.fundaciontextil.usuarios.error.CodigoError;
import com.fundaciontextil.usuarios.model.Conversacion;
import com.fundaciontextil.usuarios.model.ConversacionAbierta;
import com.fundaciontextil.usuarios.model.ConversacionResponse;
import com.fundaciontextil.usuarios.model.EmprendedoraVista;
import com.fundaciontextil.usuarios.model.Estado;
import com.fundaciontextil.usuarios.model.Mensaje;
import com.fundaciontextil.usuarios.model.MensajeResponse;
import com.fundaciontextil.usuarios.model.Usuario;
import com.fundaciontextil.usuarios.repository.ConversacionRepository;
import com.fundaciontextil.usuarios.repository.EmprendedoraVistaRepository;
import com.fundaciontextil.usuarios.repository.MensajeRepository;
import com.fundaciontextil.usuarios.repository.UsuarioRepository;
import com.fundaciontextil.usuarios.seguridad.UsuarioAutenticado;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class ChatService {

    private static final int LARGO_MAXIMO_MENSAJE = 1000;
    private static final long SIN_FICHA = -1L;

    private final ConversacionRepository conversaciones;
    private final MensajeRepository mensajes;
    private final EmprendedoraVistaRepository emprendedoras;
    private final UsuarioRepository usuarios;

    public ChatService(
            ConversacionRepository conversaciones,
            MensajeRepository mensajes,
            EmprendedoraVistaRepository emprendedoras,
            UsuarioRepository usuarios) {
        this.conversaciones = conversaciones;
        this.mensajes = mensajes;
        this.emprendedoras = emprendedoras;
        this.usuarios = usuarios;
    }

    @Transactional
    public ConversacionAbierta abrir(Long emprendedoraId, UsuarioAutenticado solicitante) {
        EmprendedoraVista ficha = emprendedoras.findById(emprendedoraId)
                .filter(this::estaValidada)
                .orElseThrow(() -> new ApiException(CodigoError.NO_ENCONTRADO));
        if (ficha.getUsuarioId().equals(solicitante.id())) {
            throw new ApiException(CodigoError.DATOS_INVALIDOS);
        }
        Optional<Conversacion> existente = conversaciones.findByClienteIdAndEmprendedoraId(solicitante.id(), emprendedoraId);
        Conversacion conversacion = existente.orElseGet(
                () -> conversaciones.save(new Conversacion(solicitante.id(), emprendedoraId)));
        return new ConversacionAbierta(resumen(conversacion, solicitante.id()), existente.isEmpty());
    }

    @Transactional(readOnly = true)
    public List<ConversacionResponse> bandeja(UsuarioAutenticado solicitante) {
        Long fichaPropia = emprendedoras.findByUsuarioId(solicitante.id()).map(EmprendedoraVista::getId).orElse(SIN_FICHA);
        return conversaciones.findByClienteIdOrEmprendedoraId(solicitante.id(), fichaPropia).stream()
                .map(conversacion -> resumen(conversacion, solicitante.id()))
                .sorted(Comparator.comparing(ConversacionResponse::actualizadaEn).reversed())
                .toList();
    }

    @Transactional(readOnly = true)
    public List<MensajeResponse> mensajes(Long conversacionId, Long despuesDe, UsuarioAutenticado solicitante) {
        exigirParticipante(conversacionId, solicitante.id());
        return mensajes.findByConversacionIdAndIdGreaterThanOrderByIdAsc(conversacionId, despuesDe == null ? 0L : despuesDe)
                .stream()
                .map(mensaje -> MensajeResponse.de(mensaje, solicitante.id()))
                .toList();
    }

    @Transactional
    public MensajeResponse enviar(Long conversacionId, String texto, UsuarioAutenticado solicitante) {
        exigirParticipante(conversacionId, solicitante.id());
        String limpio = texto == null ? "" : texto.trim();
        if (limpio.isEmpty() || limpio.length() > LARGO_MAXIMO_MENSAJE) {
            throw new ApiException(CodigoError.DATOS_INVALIDOS);
        }
        Mensaje guardado = mensajes.save(new Mensaje(conversacionId, solicitante.id(), limpio));
        return MensajeResponse.de(guardado, solicitante.id());
    }

    @Transactional
    public void marcarLeida(Long conversacionId, UsuarioAutenticado solicitante) {
        exigirParticipante(conversacionId, solicitante.id());
        mensajes.marcarLeidos(conversacionId, solicitante.id());
    }

    private void exigirParticipante(Long conversacionId, Long usuarioId) {
        Conversacion conversacion = conversaciones.findById(conversacionId)
                .orElseThrow(() -> new ApiException(CodigoError.NO_ENCONTRADO));
        if (!conversacion.getClienteId().equals(usuarioId) && !esDuenaDeLaFicha(conversacion, usuarioId)) {
            throw new ApiException(CodigoError.PROHIBIDO);
        }
    }

    private boolean esDuenaDeLaFicha(Conversacion conversacion, Long usuarioId) {
        return emprendedoras.findById(conversacion.getEmprendedoraId())
                .map(ficha -> ficha.getUsuarioId().equals(usuarioId))
                .orElse(false);
    }

    private boolean estaValidada(EmprendedoraVista ficha) {
        return usuarios.findById(ficha.getUsuarioId())
                .map(usuario -> usuario.getEstado() == Estado.VALIDADA)
                .orElse(false);
    }

    private ConversacionResponse resumen(Conversacion conversacion, Long lector) {
        boolean soyEmprendedora = !conversacion.getClienteId().equals(lector);
        Optional<Mensaje> ultimo = mensajes.findFirstByConversacionIdOrderByIdDesc(conversacion.getId());
        return new ConversacionResponse(
                conversacion.getId(),
                conversacion.getEmprendedoraId(),
                soyEmprendedora ? nombreDelCliente(conversacion) : nombreDelEmprendimiento(conversacion),
                soyEmprendedora,
                ultimo.map(Mensaje::getTexto).orElse(null),
                ultimo.map(Mensaje::getCreadoEn).orElse(conversacion.getCreadoEn()),
                mensajes.countByConversacionIdAndAutorIdNotAndLeidoFalse(conversacion.getId(), lector));
    }

    private String nombreDelCliente(Conversacion conversacion) {
        return usuarios.findById(conversacion.getClienteId()).map(Usuario::getNombre).orElse("Cuenta eliminada");
    }

    private String nombreDelEmprendimiento(Conversacion conversacion) {
        return emprendedoras.findById(conversacion.getEmprendedoraId())
                .map(EmprendedoraVista::getEmprendimiento)
                .orElse("Emprendimiento eliminado");
    }
}
