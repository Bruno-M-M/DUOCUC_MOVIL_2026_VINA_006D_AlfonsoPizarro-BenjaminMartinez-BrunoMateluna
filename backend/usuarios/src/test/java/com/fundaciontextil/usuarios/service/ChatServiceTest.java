package com.fundaciontextil.usuarios.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.fundaciontextil.usuarios.error.ApiException;
import com.fundaciontextil.usuarios.error.CodigoError;
import com.fundaciontextil.usuarios.model.Conversacion;
import com.fundaciontextil.usuarios.model.ConversacionAbierta;
import com.fundaciontextil.usuarios.model.ConversacionResponse;
import com.fundaciontextil.usuarios.model.EmprendedoraVista;
import com.fundaciontextil.usuarios.model.Estado;
import com.fundaciontextil.usuarios.model.Mensaje;
import com.fundaciontextil.usuarios.model.MensajeResponse;
import com.fundaciontextil.usuarios.model.Rol;
import com.fundaciontextil.usuarios.model.Usuario;
import com.fundaciontextil.usuarios.repository.ConversacionRepository;
import com.fundaciontextil.usuarios.repository.EmprendedoraVistaRepository;
import com.fundaciontextil.usuarios.repository.MensajeRepository;
import com.fundaciontextil.usuarios.repository.UsuarioRepository;
import com.fundaciontextil.usuarios.seguridad.UsuarioAutenticado;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.test.util.ReflectionTestUtils;

class ChatServiceTest {

    private static final long CAMILA = 1L;
    private static final long MARCELA = 2L;
    private static final long INTRUSA = 9L;
    private static final long FICHA = 10L;
    private static final long CONVERSACION = 50L;

    private static final UsuarioAutenticado COMO_CAMILA = new UsuarioAutenticado(CAMILA, "CLIENTE");
    private static final UsuarioAutenticado COMO_MARCELA = new UsuarioAutenticado(MARCELA, "EMPRENDEDORA");
    private static final UsuarioAutenticado COMO_INTRUSA = new UsuarioAutenticado(INTRUSA, "CLIENTE");

    private final ConversacionRepository conversaciones = mock(ConversacionRepository.class);
    private final MensajeRepository mensajes = mock(MensajeRepository.class);
    private final EmprendedoraVistaRepository emprendedoras = mock(EmprendedoraVistaRepository.class);
    private final UsuarioRepository usuarios = mock(UsuarioRepository.class);
    private final ChatService servicio = new ChatService(conversaciones, mensajes, emprendedoras, usuarios);

    private final EmprendedoraVista telarVerde = mock(EmprendedoraVista.class);
    private final Conversacion conversacion = conCampo(new Conversacion(CAMILA, FICHA), CONVERSACION);

    @BeforeEach
    void preparar() {
        when(telarVerde.getId()).thenReturn(FICHA);
        when(telarVerde.getUsuarioId()).thenReturn(MARCELA);
        when(telarVerde.getEmprendimiento()).thenReturn("Telar Verde");
        when(emprendedoras.findById(FICHA)).thenReturn(Optional.of(telarVerde));
        when(usuarios.findById(CAMILA)).thenReturn(Optional.of(usuario("Camila Rojas", Rol.CLIENTE, Estado.VALIDADA)));
        when(usuarios.findById(MARCELA)).thenReturn(Optional.of(usuario("Marcela Soto", Rol.EMPRENDEDORA, Estado.VALIDADA)));
        when(conversaciones.findById(CONVERSACION)).thenReturn(Optional.of(conversacion));
        when(mensajes.findFirstByConversacionIdOrderByIdDesc(anyLong())).thenReturn(Optional.empty());
    }

    @Test
    void abrir_crea_la_conversacion_la_primera_vez() {
        when(conversaciones.findByClienteIdAndEmprendedoraId(CAMILA, FICHA)).thenReturn(Optional.empty());
        when(conversaciones.save(any())).thenReturn(conversacion);

        ConversacionAbierta abierta = servicio.abrir(FICHA, COMO_CAMILA);

        assertThat(abierta.nueva()).isTrue();
        assertThat(abierta.conversacion().id()).isEqualTo(CONVERSACION);
        assertThat(abierta.conversacion().contraparte()).isEqualTo("Telar Verde");
        assertThat(abierta.conversacion().soyEmprendedora()).isFalse();
    }

    @Test
    void abrir_devuelve_la_conversacion_que_ya_existe_sin_duplicarla() {
        when(conversaciones.findByClienteIdAndEmprendedoraId(CAMILA, FICHA)).thenReturn(Optional.of(conversacion));

        ConversacionAbierta abierta = servicio.abrir(FICHA, COMO_CAMILA);

        assertThat(abierta.nueva()).isFalse();
        verify(conversaciones, never()).save(any());
    }

    @Test
    void abrir_una_ficha_inexistente_responde_NO_ENCONTRADO() {
        when(emprendedoras.findById(77L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> servicio.abrir(77L, COMO_CAMILA))
                .isInstanceOf(ApiException.class)
                .extracting("codigo").isEqualTo(CodigoError.NO_ENCONTRADO);
    }

    @Test
    void abrir_una_ficha_que_no_esta_validada_responde_NO_ENCONTRADO() {
        when(usuarios.findById(MARCELA)).thenReturn(Optional.of(usuario("Marcela Soto", Rol.EMPRENDEDORA, Estado.PENDIENTE)));

        assertThatThrownBy(() -> servicio.abrir(FICHA, COMO_CAMILA))
                .isInstanceOf(ApiException.class)
                .extracting("codigo").isEqualTo(CodigoError.NO_ENCONTRADO);
    }

    @Test
    void la_emprendedora_no_puede_escribirse_a_si_misma() {
        assertThatThrownBy(() -> servicio.abrir(FICHA, COMO_MARCELA))
                .isInstanceOf(ApiException.class)
                .extracting("codigo").isEqualTo(CodigoError.DATOS_INVALIDOS);
        verify(conversaciones, never()).save(any());
    }

    @Test
    void la_bandeja_de_la_emprendedora_muestra_el_nombre_del_cliente_y_los_no_leidos() {
        when(emprendedoras.findByUsuarioId(MARCELA)).thenReturn(Optional.of(telarVerde));
        when(conversaciones.findByClienteIdOrEmprendedoraId(MARCELA, FICHA)).thenReturn(List.of(conversacion));
        when(mensajes.findFirstByConversacionIdOrderByIdDesc(CONVERSACION))
                .thenReturn(Optional.of(mensaje(7L, CAMILA, "Hola, ¿hacen arreglos?")));
        when(mensajes.countByConversacionIdAndAutorIdNotAndLeidoFalse(CONVERSACION, MARCELA)).thenReturn(2L);

        List<ConversacionResponse> bandeja = servicio.bandeja(COMO_MARCELA);

        assertThat(bandeja).singleElement().satisfies(c -> {
            assertThat(c.contraparte()).isEqualTo("Camila Rojas");
            assertThat(c.soyEmprendedora()).isTrue();
            assertThat(c.ultimoMensaje()).isEqualTo("Hola, ¿hacen arreglos?");
            assertThat(c.noLeidos()).isEqualTo(2L);
        });
    }

    @Test
    void la_bandeja_de_un_cliente_sin_ficha_busca_solo_sus_conversaciones() {
        when(emprendedoras.findByUsuarioId(CAMILA)).thenReturn(Optional.empty());
        when(conversaciones.findByClienteIdOrEmprendedoraId(CAMILA, -1L)).thenReturn(List.of());

        assertThat(servicio.bandeja(COMO_CAMILA)).isEmpty();
    }

    @Test
    void la_bandeja_va_ordenada_por_la_actividad_mas_reciente() {
        Conversacion antigua = conCampo(new Conversacion(CAMILA, FICHA), 51L);
        ReflectionTestUtils.setField(antigua, "creadoEn", Instant.parse("2026-01-01T00:00:00Z"));
        when(emprendedoras.findByUsuarioId(CAMILA)).thenReturn(Optional.empty());
        when(conversaciones.findByClienteIdOrEmprendedoraId(CAMILA, -1L)).thenReturn(List.of(antigua, conversacion));

        assertThat(servicio.bandeja(COMO_CAMILA)).extracting(ConversacionResponse::id).containsExactly(CONVERSACION, 51L);
    }

    @Test
    void los_participantes_leen_los_mensajes_marcando_los_propios() {
        when(mensajes.findByConversacionIdAndIdGreaterThanOrderByIdAsc(CONVERSACION, 0L))
                .thenReturn(List.of(mensaje(1L, CAMILA, "Hola"), mensaje(2L, MARCELA, "¡Hola Camila!")));

        List<MensajeResponse> vistos = servicio.mensajes(CONVERSACION, null, COMO_MARCELA);

        assertThat(vistos).extracting(MensajeResponse::propio).containsExactly(false, true);
    }

    @Test
    void leer_mensajes_de_otra_conversacion_responde_PROHIBIDO() {
        assertThatThrownBy(() -> servicio.mensajes(CONVERSACION, 0L, COMO_INTRUSA))
                .isInstanceOf(ApiException.class)
                .extracting("codigo").isEqualTo(CodigoError.PROHIBIDO);
    }

    @Test
    void una_conversacion_inexistente_responde_NO_ENCONTRADO() {
        when(conversaciones.findById(99L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> servicio.mensajes(99L, 0L, COMO_CAMILA))
                .isInstanceOf(ApiException.class)
                .extracting("codigo").isEqualTo(CodigoError.NO_ENCONTRADO);
    }

    @Test
    void enviar_guarda_el_texto_sin_espacios_sobrantes() {
        when(mensajes.save(any())).thenAnswer(invocacion -> conCampo(invocacion.getArgument(0), 3L));

        MensajeResponse enviado = servicio.enviar(CONVERSACION, "  ¿Tienen bolsos?  ", COMO_CAMILA);

        ArgumentCaptor<Mensaje> guardado = ArgumentCaptor.forClass(Mensaje.class);
        verify(mensajes).save(guardado.capture());
        assertThat(guardado.getValue().getTexto()).isEqualTo("¿Tienen bolsos?");
        assertThat(guardado.getValue().getAutorId()).isEqualTo(CAMILA);
        assertThat(enviado.propio()).isTrue();
    }

    @Test
    void enviar_un_texto_vacio_o_muy_largo_responde_DATOS_INVALIDOS() {
        for (String texto : new String[] {"   ", null, "a".repeat(1001)}) {
            assertThatThrownBy(() -> servicio.enviar(CONVERSACION, texto, COMO_CAMILA))
                    .isInstanceOf(ApiException.class)
                    .extracting("codigo").isEqualTo(CodigoError.DATOS_INVALIDOS);
        }
        verify(mensajes, never()).save(any());
    }

    @Test
    void enviar_a_una_conversacion_ajena_responde_PROHIBIDO() {
        assertThatThrownBy(() -> servicio.enviar(CONVERSACION, "Hola", COMO_INTRUSA))
                .isInstanceOf(ApiException.class)
                .extracting("codigo").isEqualTo(CodigoError.PROHIBIDO);
        verify(mensajes, never()).save(any());
    }

    @Test
    void marcar_leida_marca_solo_los_mensajes_de_la_otra_persona() {
        servicio.marcarLeida(CONVERSACION, COMO_MARCELA);

        verify(mensajes).marcarLeidos(CONVERSACION, MARCELA);
    }

    @Test
    void marcar_leida_una_conversacion_ajena_responde_PROHIBIDO() {
        assertThatThrownBy(() -> servicio.marcarLeida(CONVERSACION, COMO_INTRUSA))
                .isInstanceOf(ApiException.class)
                .extracting("codigo").isEqualTo(CodigoError.PROHIBIDO);
        verify(mensajes, never()).marcarLeidos(anyLong(), anyLong());
    }

    private static Usuario usuario(String nombre, Rol rol, Estado estado) {
        return new Usuario(nombre, "x@ejemplo.cl", "rut", "clave", "sal", rol, estado);
    }

    private static Mensaje mensaje(long id, long autor, String texto) {
        return conCampo(new Mensaje(CONVERSACION, autor, texto), id);
    }

    private static <T> T conCampo(T entidad, long id) {
        ReflectionTestUtils.setField(entidad, "id", id);
        return entidad;
    }
}
