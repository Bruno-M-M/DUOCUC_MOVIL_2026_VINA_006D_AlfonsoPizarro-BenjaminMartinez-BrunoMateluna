package com.fundaciontextil.usuarios.controller;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.fundaciontextil.usuarios.error.ApiException;
import com.fundaciontextil.usuarios.error.CodigoError;
import com.fundaciontextil.usuarios.model.Estado;
import com.fundaciontextil.usuarios.model.PerfilRequest;
import com.fundaciontextil.usuarios.model.Rol;
import com.fundaciontextil.usuarios.model.SesionResponse;
import com.fundaciontextil.usuarios.model.UsuarioResponse;
import com.fundaciontextil.usuarios.seguridad.Autenticacion;
import com.fundaciontextil.usuarios.seguridad.UsuarioAutenticado;
import com.fundaciontextil.usuarios.service.UsuarioService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

@WebMvcTest({UsuarioController.class, SesionController.class})
class UsuarioControllerTest {

    private static final UsuarioResponse CAMILA =
            new UsuarioResponse(5L, "Camila Rojas", "camila@ejemplo.cl", Rol.CLIENTE, Estado.VALIDADA, null, null, null);

    @Autowired
    private MockMvc mvc;

    @MockitoBean
    private UsuarioService servicio;

    @MockitoBean
    private Autenticacion autenticacion;

    @Test
    void registrar_responde_201_con_usuario_y_token() throws Exception {
        when(servicio.registrar(any())).thenReturn(new SesionResponse(CAMILA, "token"));

        mvc.perform(post("/usuarios").contentType(MediaType.APPLICATION_JSON).content("""
                        {"nombre":"Camila Rojas","correo":"camila@ejemplo.cl","rut":"12.345.678-5","clave":"telar2030","rol":"CLIENTE"}
                        """))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.token").value("token"))
                .andExpect(jsonPath("$.usuario.id").value(5))
                .andExpect(jsonPath("$.usuario.rol").value("CLIENTE"))
                .andExpect(jsonPath("$.usuario.clave").doesNotExist());
    }

    @Test
    void registrar_sin_campos_obligatorios_responde_DATOS_INVALIDOS() throws Exception {
        mvc.perform(post("/usuarios").contentType(MediaType.APPLICATION_JSON).content("""
                        {"nombre":"","correo":"camila@ejemplo.cl","rol":"CLIENTE"}
                        """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.codigo").value("DATOS_INVALIDOS"));
        verify(servicio, never()).registrar(any());
    }

    @Test
    void registrar_con_un_rol_desconocido_responde_DATOS_INVALIDOS() throws Exception {
        mvc.perform(post("/usuarios").contentType(MediaType.APPLICATION_JSON).content("""
                        {"nombre":"Camila Rojas","correo":"camila@ejemplo.cl","rut":"12.345.678-5","clave":"telar2030","rol":"JEFA"}
                        """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.codigo").value("DATOS_INVALIDOS"));
    }

    @Test
    void un_correo_repetido_responde_409() throws Exception {
        when(servicio.registrar(any())).thenThrow(new ApiException(CodigoError.CORREO_YA_REGISTRADO));

        mvc.perform(post("/usuarios").contentType(MediaType.APPLICATION_JSON).content("""
                        {"nombre":"Camila Rojas","correo":"camila@ejemplo.cl","rut":"12.345.678-5","clave":"telar2030","rol":"CLIENTE"}
                        """))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.codigo").value("CORREO_YA_REGISTRADO"));
    }

    @Test
    void iniciar_sesion_responde_200_y_credenciales_malas_401() throws Exception {
        when(servicio.iniciarSesion(any())).thenReturn(new SesionResponse(CAMILA, "token"));

        mvc.perform(post("/sesiones").contentType(MediaType.APPLICATION_JSON).content("""
                        {"correo":"camila@ejemplo.cl","clave":"telar2030"}
                        """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.token").value("token"));

        when(servicio.iniciarSesion(any())).thenThrow(new ApiException(CodigoError.CREDENCIALES_INCORRECTAS));

        mvc.perform(post("/sesiones").contentType(MediaType.APPLICATION_JSON).content("""
                        {"correo":"camila@ejemplo.cl","clave":"otra-clave1"}
                        """))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.codigo").value("CREDENCIALES_INCORRECTAS"));
    }

    @Test
    void ver_el_perfil_usa_el_token_de_la_cabecera() throws Exception {
        UsuarioAutenticado camila = new UsuarioAutenticado(5L, "CLIENTE");
        when(autenticacion.requerir("Bearer abc")).thenReturn(camila);
        when(servicio.obtener(5L, camila)).thenReturn(CAMILA);

        mvc.perform(get("/usuarios/5").header(HttpHeaders.AUTHORIZATION, "Bearer abc"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.correo").value("camila@ejemplo.cl"));
    }

    @Test
    void ver_el_perfil_sin_token_responde_401() throws Exception {
        when(autenticacion.requerir(null)).thenThrow(new ApiException(CodigoError.NO_AUTENTICADO));

        mvc.perform(get("/usuarios/5"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.codigo").value("NO_AUTENTICADO"));
    }

    @Test
    void editar_el_perfil_de_otra_persona_responde_403() throws Exception {
        UsuarioAutenticado otra = new UsuarioAutenticado(9L, "CLIENTE");
        when(autenticacion.requerir("Bearer abc")).thenReturn(otra);
        when(servicio.actualizarPerfil(eq(5L), eq(otra), any(PerfilRequest.class)))
                .thenThrow(new ApiException(CodigoError.PROHIBIDO));

        mvc.perform(put("/usuarios/5").header(HttpHeaders.AUTHORIZATION, "Bearer abc").contentType(MediaType.APPLICATION_JSON).content("""
                        {"nombre":"Otra Persona","telefono":null,"region":null,"comuna":null}
                        """))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.codigo").value("PROHIBIDO"));
    }

    @Test
    void un_id_que_no_es_numero_responde_DATOS_INVALIDOS() throws Exception {
        mvc.perform(get("/usuarios/abc").header(HttpHeaders.AUTHORIZATION, "Bearer abc"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.codigo").value("DATOS_INVALIDOS"));
    }

    @Test
    void recuperar_clave_responde_202_sin_cuerpo() throws Exception {
        mvc.perform(post("/usuarios/recuperar-clave").contentType(MediaType.APPLICATION_JSON).content("""
                        {"correo":"nadie@ejemplo.cl"}
                        """))
                .andExpect(status().isAccepted());
    }

    @Test
    void un_metodo_no_permitido_responde_NO_ENCONTRADO() throws Exception {
        mvc.perform(get("/sesiones"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.codigo").value("NO_ENCONTRADO"));
    }
}
