package com.fundaciontextil.usuarios.controller;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.fundaciontextil.usuarios.error.ApiException;
import com.fundaciontextil.usuarios.error.CodigoError;
import com.fundaciontextil.usuarios.model.ConversacionAbierta;
import com.fundaciontextil.usuarios.model.ConversacionResponse;
import com.fundaciontextil.usuarios.model.MensajeResponse;
import com.fundaciontextil.usuarios.seguridad.Autenticacion;
import com.fundaciontextil.usuarios.seguridad.UsuarioAutenticado;
import com.fundaciontextil.usuarios.service.ChatService;
import java.time.Instant;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

@WebMvcTest(ConversacionController.class)
class ConversacionControllerTest {

    private static final String TOKEN = "Bearer token";
    private static final UsuarioAutenticado CAMILA = new UsuarioAutenticado(1L, "CLIENTE");
    private static final Instant AHORA = Instant.parse("2026-12-10T15:30:00Z");
    private static final ConversacionResponse CON_TELAR_VERDE =
            new ConversacionResponse(50L, 10L, "Telar Verde", false, "Hola", AHORA, 1L);

    @Autowired
    private MockMvc mvc;

    @MockitoBean
    private ChatService servicio;

    @MockitoBean
    private Autenticacion autenticacion;

    @BeforeEach
    void preparar() {
        when(autenticacion.requerir(TOKEN)).thenReturn(CAMILA);
    }

    @Test
    void abrir_una_conversacion_nueva_responde_201() throws Exception {
        when(servicio.abrir(10L, CAMILA)).thenReturn(new ConversacionAbierta(CON_TELAR_VERDE, true));

        mvc.perform(post("/conversaciones").header(HttpHeaders.AUTHORIZATION, TOKEN)
                        .contentType(MediaType.APPLICATION_JSON).content("{\"emprendedoraId\":10}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").value(50))
                .andExpect(jsonPath("$.contraparte").value("Telar Verde"))
                .andExpect(jsonPath("$.noLeidos").value(1));
    }

    @Test
    void abrir_una_conversacion_existente_responde_200() throws Exception {
        when(servicio.abrir(10L, CAMILA)).thenReturn(new ConversacionAbierta(CON_TELAR_VERDE, false));

        mvc.perform(post("/conversaciones").header(HttpHeaders.AUTHORIZATION, TOKEN)
                        .contentType(MediaType.APPLICATION_JSON).content("{\"emprendedoraId\":10}"))
                .andExpect(status().isOk());
    }

    @Test
    void abrir_sin_emprendedora_responde_DATOS_INVALIDOS() throws Exception {
        mvc.perform(post("/conversaciones").header(HttpHeaders.AUTHORIZATION, TOKEN)
                        .contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.codigo").value("DATOS_INVALIDOS"));
        verify(servicio, never()).abrir(anyLong(), any());
    }

    @Test
    void sin_token_responde_NO_AUTENTICADO() throws Exception {
        when(autenticacion.requerir(null)).thenThrow(new ApiException(CodigoError.NO_AUTENTICADO));

        mvc.perform(get("/conversaciones"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.codigo").value("NO_AUTENTICADO"));
    }

    @Test
    void la_bandeja_lista_las_conversaciones() throws Exception {
        when(servicio.bandeja(CAMILA)).thenReturn(List.of(CON_TELAR_VERDE));

        mvc.perform(get("/conversaciones").header(HttpHeaders.AUTHORIZATION, TOKEN))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].contraparte").value("Telar Verde"))
                .andExpect(jsonPath("$[0].actualizadaEn").value("2026-12-10T15:30:00Z"));
    }

    @Test
    void los_mensajes_se_piden_despues_del_ultimo_conocido() throws Exception {
        when(servicio.mensajes(50L, 7L, CAMILA)).thenReturn(List.of(new MensajeResponse(8L, "Hola", true, false, AHORA)));

        mvc.perform(get("/conversaciones/50/mensajes").param("despuesDe", "7").header(HttpHeaders.AUTHORIZATION, TOKEN))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].id").value(8))
                .andExpect(jsonPath("$[0].propio").value(true));
    }

    @Test
    void sin_despuesDe_se_piden_todos_los_mensajes() throws Exception {
        when(servicio.mensajes(50L, 0L, CAMILA)).thenReturn(List.of());

        mvc.perform(get("/conversaciones/50/mensajes").header(HttpHeaders.AUTHORIZATION, TOKEN))
                .andExpect(status().isOk());
        verify(servicio).mensajes(50L, 0L, CAMILA);
    }

    @Test
    void los_mensajes_de_una_conversacion_ajena_responden_PROHIBIDO() throws Exception {
        when(servicio.mensajes(eq(50L), anyLong(), any())).thenThrow(new ApiException(CodigoError.PROHIBIDO));

        mvc.perform(get("/conversaciones/50/mensajes").header(HttpHeaders.AUTHORIZATION, TOKEN))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.codigo").value("PROHIBIDO"));
    }

    @Test
    void enviar_un_mensaje_responde_201() throws Exception {
        when(servicio.enviar(50L, "¿Tienen bolsos?", CAMILA))
                .thenReturn(new MensajeResponse(9L, "¿Tienen bolsos?", true, false, AHORA));

        mvc.perform(post("/conversaciones/50/mensajes").header(HttpHeaders.AUTHORIZATION, TOKEN)
                        .contentType(MediaType.APPLICATION_JSON).content("{\"texto\":\"¿Tienen bolsos?\"}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").value(9));
    }

    @Test
    void enviar_un_mensaje_vacio_responde_DATOS_INVALIDOS() throws Exception {
        mvc.perform(post("/conversaciones/50/mensajes").header(HttpHeaders.AUTHORIZATION, TOKEN)
                        .contentType(MediaType.APPLICATION_JSON).content("{\"texto\":\"\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.codigo").value("DATOS_INVALIDOS"));
        verify(servicio, never()).enviar(anyLong(), anyString(), any());
    }

    @Test
    void marcar_leida_responde_204() throws Exception {
        mvc.perform(post("/conversaciones/50/leida").header(HttpHeaders.AUTHORIZATION, TOKEN))
                .andExpect(status().isNoContent());
        verify(servicio).marcarLeida(50L, CAMILA);
    }
}
